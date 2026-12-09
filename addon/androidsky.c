// libvkprb0.so for Android Sky: a pass-through Vulkan layer between the game and the GPU driver.
//
// What it does:
//  - Import/Export Saves (see the save section below).
//  - On GPUs that need it (Adreno 650: Retroid Pocket Flip 2 / 5 / Mini), fixes two drawing bugs:
//      * targeting static: draws only one health/shield bar piece per frame (the first row's fill)
//      * pulse-drive lines: hides the shader that draws them
//    Override with /sdcard/Android/data/android.sky/files/fixes.txt containing "on" or "off".
//  - Grass is hidden when Planet Quality is Standard (read live from the game's own graphics settings).
#define VK_NO_PROTOTYPES
#include <vulkan/vulkan.h>
#include <dlfcn.h>
#include <pthread.h>
#include <stdatomic.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <time.h>
#include <unistd.h>
#include <dirent.h>
#include <errno.h>
#include <fcntl.h>
#include <math.h>
#include <stdarg.h>
#include <android/log.h>

#ifndef PKG
#define PKG "android.sky"
#endif
#define FILES "/sdcard/Android/data/" PKG "/files"
#define EXPORT __attribute__((visibility("default")))
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "androidsky", __VA_ARGS__)

void *g_real[128];
extern const char *g_names[];
extern const int g_nnames;
static void *g_vk;
static void *real(const char *n) {
    for (int i = 0; i < g_nnames; i++) if (!strcmp(g_names[i], n)) return g_real[i];
    return dlsym(g_vk, n);
}

#define BARS  0x7b75854b49a60b04ULL   // health/shield bars (and the targeting static)
#define PULSE 0x3eb4b226c361357eULL   // pulse-drive vertical lines
#define GRASS 0x14730db393aae343ULL   // grass
static int g_gpufix = -1;             // -1 unknown yet, 0/1 = this GPU needs the fixes
static int g_fixes, g_nograss;

// ---------- tables ----------
typedef struct { _Atomic uint64_t key; uint64_t hash; } MEnt;   // shader module -> hash
enum { M_NONE = 0, M_SKIP = 1, M_BARS = 2 };
typedef struct {
    _Atomic uint64_t key;
    uint64_t vs, fs;
    _Atomic uint8_t mode;
    uint32_t vbind, vstride, voff, vfmt;  // vertex attribute location 0
} PEnt;
typedef struct {
    _Atomic uint64_t key; PEnt *gfx;
    uint64_t vb[4], vbo[4], ib, ibo; uint32_t ibt;
    int nrw, prw; float rw[48][3]; uint8_t rvis[48], rcnt[48];  // bar rows drawn in this command buffer (left, top, bottom)
} CEnt;
// buffer -> memory, memory -> mapping (for reading vertex positions)
typedef struct { _Atomic uint64_t key; uint64_t mem, off; } BEnt;
typedef struct { _Atomic uint64_t key; uint64_t size; char *_Atomic ptr; uint64_t moff, msize; } XEnt;
#define BN 65536
#define XN 16384
#define MN 65536
#define PN 65536
#define CN 16384
static BEnt *B; static XEnt *X; static MEnt *M; static PEnt *P; static CEnt *C;
static pthread_mutex_t g_mu = PTHREAD_MUTEX_INITIALIZER;

static inline uint32_t hh(uint64_t k) { k ^= k >> 33; k *= 0xff51afd7ed558ccdULL; k ^= k >> 33; return (uint32_t)k; }
#define FIND(T, N, k, ins)                                                                   \
    for (uint32_t i = hh(k) & (N - 1), n = 0; n < N; i = (i + 1) & (N - 1), n++) {           \
        uint64_t v = atomic_load_explicit(&T[i].key, memory_order_acquire);                  \
        if (v == k) return &T[i];                                                            \
        if (!v) return ins ? &T[i] : 0;                                                      \
    }                                                                                        \
    return 0;
static MEnt *mfind(uint64_t k) { FIND(M, MN, k, 0) }
static MEnt *mins(uint64_t k) { FIND(M, MN, k, 1) }
static PEnt *pfind(uint64_t k) { FIND(P, PN, k, 0) }
static PEnt *pins(uint64_t k) { FIND(P, PN, k, 1) }
static BEnt *bfind(uint64_t k) { FIND(B, BN, k, 0) }
static BEnt *bins(uint64_t k) { FIND(B, BN, k, 1) }
static XEnt *xfind(uint64_t k) { FIND(X, XN, k, 0) }
static XEnt *xins(uint64_t k) { FIND(X, XN, k, 1) }
static CEnt *cget(uint64_t k) {
    for (uint32_t i = hh(k) & (CN - 1), n = 0; n < CN; i = (i + 1) & (CN - 1), n++) {
        uint64_t v = atomic_load_explicit(&C[i].key, memory_order_acquire);
        if (v == k) return &C[i];
        if (!v) {
            uint64_t z = 0;
            if (atomic_compare_exchange_strong(&C[i].key, &z, k) || z == k) return &C[i];
        }
    }
    return 0;
}

// what to do with one pipeline's draws; caller holds g_mu
static void classify(PEnt *p) {
    int mode = M_NONE;
    if (g_fixes && p->fs == PULSE) mode = M_SKIP;
    if (g_fixes && p->fs == BARS) mode = M_BARS;
    if (g_nograss && (p->vs == GRASS || p->fs == GRASS)) mode = M_SKIP;
    atomic_store(&p->mode, mode);
}

// ---------- settings (re-checked every 2 s) ----------
#define GFXSET FILES "/Library/Application Support/HelloGames/NMS/SETTINGS/TkGraphicsSettings.mxml"
// Planet Quality from the game's own graphics settings: Standard ("Low") = no grass
static int read_nograss(void) {
    FILE *f = fopen(GFXSET, "r"); if (!f) return 0;
    char buf[16384]; size_t n = fread(buf, 1, sizeof buf - 1, f); fclose(f); buf[n] = 0;
    char *p = strstr(buf, "\"PlanetQuality\""); if (!p) return 0;
    p = strstr(p, "\"GraphicDetail\" value=\""); if (!p) return 0;
    p += strlen("\"GraphicDetail\" value=\"");
    return !strncmp(p, "Low\"", 4);
}
static time_t g_mt[2]; static int g_lastgpu = -2;
static void reload(int force) {
    struct stat st; time_t mt[2];   // ctime changes on every write
    mt[0] = stat(GFXSET, &st) ? 0 : st.st_ctime * 1000003 + st.st_size;
    mt[1] = stat(FILES "/fixes.txt", &st) ? 0 : st.st_ctime * 1000003 + st.st_size;
    if (!force && !memcmp(mt, g_mt, sizeof mt) && g_lastgpu == g_gpufix) return;
    memcpy(g_mt, mt, sizeof mt); g_lastgpu = g_gpufix;
    char ov[16] = {0}; FILE *fo = fopen(FILES "/fixes.txt", "r");
    if (fo) { if (fscanf(fo, "%15s", ov) != 1) ov[0] = 0; fclose(fo); }
    pthread_mutex_lock(&g_mu);
    g_fixes = !strcmp(ov, "on") ? 1 : !strcmp(ov, "off") ? 0 : g_gpufix == 1;
    g_nograss = read_nograss();
    for (int i = 0; i < PN; i++) if (atomic_load(&P[i].key)) classify(&P[i]);
    pthread_mutex_unlock(&g_mu);
    LOGI("settings: fixes=%d nograss=%d", g_fixes, g_nograss);
}
static void *watcher(void *a) {
    (void)a;
    for (;;) { sleep(2); reload(0); }
    return 0;
}

// ---------- save Import / Export (runs once at startup, before the game reads saves) ----------
// Visible in the Android Files app under "No Man's Sky" (the app's Documents folder):
//   Import Saves/   drop save.hg + mf_save.hg (any numbering, or a folder holding them); each save goes into the
//             next free slot and the dropped files are moved to Import Saves/Imported/<time>/.
//   Export Saves/   a copy of all current saves, refreshed every time the game starts.
#define SAVEDIR "/sdcard/Android/data/" PKG "/files/Library/Application Support/HelloGames/NMS"
#define DOCS "/data/data/" PKG "/files/Documents"
#define MAXSLOT 15
static FILE *g_ilog;
static void ilog(const char *fmt, ...) {
    char b[512]; va_list ap; va_start(ap, fmt); vsnprintf(b, sizeof b, fmt, ap); va_end(ap);
    LOGI("saves: %s", b);
    if (!g_ilog) g_ilog = fopen(DOCS "/Import Saves/import-log.txt", "a");
    if (g_ilog) { time_t t = time(0); struct tm tm; localtime_r(&t, &tm);
        fprintf(g_ilog, "%04d-%02d-%02d %02d:%02d:%02d  %s\n", tm.tm_year + 1900, tm.tm_mon + 1, tm.tm_mday, tm.tm_hour, tm.tm_min, tm.tm_sec, b); }
}
static void sname(char *out, size_t n, const char *dir, const char *pre, int num) {
    if (num == 1) snprintf(out, n, "%s/%ssave.hg", dir, pre); else snprintf(out, n, "%s/%ssave%d.hg", dir, pre, num);
}
static int filenum(const char *fn) {
    if (!strcmp(fn, "save.hg")) return 1;
    size_t L = strlen(fn);
    if (L > 7 && !strncmp(fn, "save", 4) && !strcmp(fn + L - 3, ".hg")) {
        int n = 0; for (size_t i = 4; i < L - 3; i++) { if (fn[i] < '0' || fn[i] > '9') return 0; n = n * 10 + fn[i] - '0'; if (n > 999) return 0; }
        return n;
    }
    return 0;
}
static int exists(const char *p) { struct stat st; return !stat(p, &st); }
static char *slurp(const char *p, size_t *n) {
    FILE *f = fopen(p, "rb"); if (!f) return 0;
    fseek(f, 0, SEEK_END); long L = ftell(f); fseek(f, 0, SEEK_SET);
    if (L < 0 || L > (512L << 20)) { fclose(f); return 0; }
    char *b = malloc(L ? L : 1); if (!b) { fclose(f); return 0; }
    if (fread(b, 1, L, f) != (size_t)L) { free(b); fclose(f); return 0; }
    fclose(f); *n = L; return b;
}
static int spit(const char *p, const void *b, size_t n) {   // write via temp file + rename
    char tmp[600]; snprintf(tmp, sizeof tmp, "%s.tmp", p);
    FILE *f = fopen(tmp, "wb"); if (!f) return 0;
    int ok = fwrite(b, 1, n, f) == n; ok = fflush(f) == 0 && ok; fsync(fileno(f)); ok = fclose(f) == 0 && ok;
    if (!ok || rename(tmp, p)) { unlink(tmp); return 0; }
    return 1;
}
static int copyf(const char *a, const char *b) { size_t n; char *d = slurp(a, &n); if (!d) return 0; int ok = spit(b, d, n); free(d); return ok; }
static void mkdirs(const char *p) {
    char b[600]; snprintf(b, sizeof b, "%s", p);
    for (char *q = b + 1; *q; q++) if (*q == '/') { *q = 0; mkdir(b, 0770); *q = '/'; }
    mkdir(b, 0770);
}
// mf_save*.hg: XXTEA, 6 rounds, key depends on the file number
#define XDELTA 0x9E3779B9u
static void mfkey(int num, uint32_t k[4]) {
    uint32_t idx = (uint32_t)num + 1, x = idx ^ 0x1422CB8Cu;
    k[0] = ((x << 13) | (x >> 19)) * 5u + 0xE6546B64u;
    const char *w = "NAESEVADNAYRTNRG"; for (int i = 1; i < 4; i++) memcpy(&k[i], w + 4 * i, 4);
}
#define MX (((z >> 5) ^ (y << 2)) + ((y >> 3) ^ (z << 4))) ^ ((s ^ y) + (k[(p & 3) ^ e] ^ z))
static void xdec(uint32_t *v, uint32_t n, const uint32_t k[4]) {
    uint32_t s = 6u * XDELTA, y = v[0], z, e, p;
    for (int r = 0; r < 6; r++) { e = (s >> 2) & 3;
        for (p = n - 1; p > 0; p--) { z = v[p - 1]; v[p] -= MX; y = v[p]; }
        z = v[n - 1]; p = 0; v[0] -= MX; y = v[0]; s -= XDELTA; }
}
static void xenc(uint32_t *v, uint32_t n, const uint32_t k[4]) {
    uint32_t s = 0, z = v[n - 1], y, e, p;
    for (int r = 0; r < 6; r++) { s += XDELTA; e = (s >> 2) & 3;
        for (p = 0; p < n - 1; p++) { y = v[p + 1]; v[p] += MX; z = v[p]; }
        y = v[0]; p = n - 1; v[n - 1] += MX; z = v[n - 1]; }
}
#undef MX
static int slot_free(int t) {
    char a[600];
    for (int f = 2 * t - 1; f <= 2 * t; f++) { sname(a, sizeof a, SAVEDIR, "", f); if (exists(a)) return 0; sname(a, sizeof a, SAVEDIR, "mf_", f); if (exists(a)) return 0; }
    return 1;
}
// import every complete save pair found in dir; moved files go to dest
static int import_dir(const char *dir, const char *dest, const char *label) {
    DIR *d = opendir(dir); if (!d) return 0;
    int nums[64], nn = 0; struct dirent *de;
    while ((de = readdir(d)) && nn < 64) {
        int n = filenum(de->d_name);
        if (n) nums[nn++] = n;
        else if (!strncmp(de->d_name, "mf_", 3) && (n = filenum(de->d_name + 3))) {
            char a[600]; sname(a, sizeof a, dir, "", n);
            if (!exists(a)) ilog("%s: %s has no matching %s next to it. Copy both files (save + mf_save), then start the game again.", label, de->d_name, a + strlen(dir) + 1);
        }
    }
    closedir(d);
    int done = 0, used[MAXSLOT + 1] = {0};
    for (int i = 0; i < nn; i++) {
        int slot = (nums[i] + 1) / 2;
        if (slot <= 0 || slot > 500 || (slot <= MAXSLOT && used[slot])) continue;
        int dup = 0; for (int j = 0; j < i; j++) if ((nums[j] + 1) / 2 == slot) dup = 1;
        if (dup) continue;
        // files of this source slot that have both halves
        int fs[2], nf = 0; char a[600], b[600];
        for (int f = 2 * slot - 1; f <= 2 * slot; f++) {
            sname(a, sizeof a, dir, "", f); sname(b, sizeof b, dir, "mf_", f);
            if (exists(a) && exists(b)) fs[nf++] = f;
            else if (exists(a) || exists(b)) ilog("%s: %s is missing its partner file (need both saveN.hg and mf_saveN.hg), skipped", label, exists(a) ? a + strlen(dir) + 1 : b + strlen(dir) + 1);
        }
        if (!nf) continue;
        int t = 0; for (int c = 1; c <= MAXSLOT; c++) if (slot_free(c)) { t = c; break; }
        if (!t) { ilog("%s: no free save slot left (all %d used); nothing imported", label, MAXSLOT); return done; }
        int ok = 1;
        for (int q = 0; q < nf && ok; q++) {
            int from = fs[q], to = 2 * t - 1 + (from - 1) % 2; size_t n;
            sname(b, sizeof b, dir, "mf_", from);
            char *mf = slurp(b, &n);
            if (!mf || n < 8 || n % 4) { ilog("%s: cannot read %s", label, b + strlen(dir) + 1); ok = 0; free(mf); break; }
            uint32_t k[4]; mfkey(from, k); xdec((uint32_t *)mf, n / 4, k);
            if (((uint32_t *)mf)[0] != 0xEEEEEEBEu) { ilog("%s: %s is not a No Man's Sky save file, skipped", label, b + strlen(dir) + 1); ok = 0; free(mf); break; }
            mfkey(to, k); xenc((uint32_t *)mf, n / 4, k);
            sname(a, sizeof a, dir, "", from);
            char sa[600], sb[600]; sname(sa, sizeof sa, SAVEDIR, "", to); sname(sb, sizeof sb, SAVEDIR, "mf_", to);
            if (!copyf(a, sa) || !spit(sb, mf, n)) { ilog("%s: writing slot %d failed (errno %d)", label, t, errno); ok = 0; unlink(sa); unlink(sb); }
            free(mf);
        }
        if (!ok) continue;
        if (t <= MAXSLOT) used[t] = 1;
        mkdirs(dest);
        for (int q = 0; q < nf; q++) {
            char m[600];
            sname(a, sizeof a, dir, "", fs[q]); sname(m, sizeof m, dest, "", fs[q]); rename(a, m);
            sname(a, sizeof a, dir, "mf_", fs[q]); sname(m, sizeof m, dest, "mf_", fs[q]); rename(a, m);
        }
        ilog("%s: save from slot %d imported into slot %d", label, slot, t);
        done++;
    }
    return done;
}
// first build used "Import" / "Export": move leftovers into the new folders, remove the old ones
static void migrate_old(void) {
    DIR *d = opendir(DOCS "/Import"); struct dirent *de;
    if (d) {
        char names[64][256]; int n = 0;
        while ((de = readdir(d)) && n < 64) if (strcmp(de->d_name, ".") && strcmp(de->d_name, "..")) snprintf(names[n++], 256, "%s", de->d_name);
        closedir(d);
        for (int i = 0; i < n; i++) {
            if (!strcmp(names[i], ".") || !strcmp(names[i], "..")) continue;
            char a[600], b[600]; snprintf(a, sizeof a, DOCS "/Import/%s", names[i]); snprintf(b, sizeof b, DOCS "/Import Saves/%s", names[i]);
            if (!exists(b)) rename(a, b);
        }
        rmdir(DOCS "/Import");
    }
    d = opendir(DOCS "/Export");
    if (d) {   // only our own mirrored copies live here
        char names[64][256]; int n = 0;
        while ((de = readdir(d)) && n < 64) { const char *fn = de->d_name; int mf = !strncmp(fn, "mf_", 3); if (filenum(mf ? fn + 3 : fn)) snprintf(names[n++], 256, "%s", fn); }
        closedir(d);
        for (int i = 0; i < n; i++) { char a[600]; snprintf(a, sizeof a, DOCS "/Export/%s", names[i]); unlink(a); }
        rmdir(DOCS "/Export");
    }
}
static void saves_io(void) {
    mkdirs(SAVEDIR); mkdirs(DOCS "/Import Saves"); mkdirs(DOCS "/Export Saves"); migrate_old();
    {
        const char *r =
            "Android Sky save folders\n\n"
            "Import Saves: copy a No Man's Sky save in here. Always copy BOTH files: save.hg + mf_save.hg\n"
            "        (any numbering, like save3.hg + mf_save3.hg, or a whole folder holding them).\n"
            "        Next time the game starts, each save is put into the next free slot.\n"
            "        The copied files are moved to Import Saves/Imported, and import-log.txt in there says what happened.\n\n"
            "Export Saves: a copy of all your saves, refreshed every time the game starts.\n"
            "        Copy them to your computer or another device from here.\n";
        spit(DOCS "/README.txt", r, strlen(r));
    }
    // Import
    time_t now = time(0); struct tm tm; localtime_r(&now, &tm);
    char dest[600], sub[600], sdest[600];
    snprintf(dest, sizeof dest, DOCS "/Import Saves/Imported/%04d%02d%02d-%02d%02d%02d", tm.tm_year + 1900, tm.tm_mon + 1, tm.tm_mday, tm.tm_hour, tm.tm_min, tm.tm_sec);
    int n = import_dir(DOCS "/Import Saves", dest, "Import Saves");
    DIR *d = opendir(DOCS "/Import Saves"); struct dirent *de;
    if (d) {
        char names[32][256]; int nd = 0;
        while ((de = readdir(d)) && nd < 32) {
            if (de->d_name[0] == '.' || !strcmp(de->d_name, "Imported")) continue;
            snprintf(sub, sizeof sub, DOCS "/Import Saves/%s", de->d_name);
            struct stat st; if (!stat(sub, &st) && S_ISDIR(st.st_mode)) snprintf(names[nd++], 256, "%s", de->d_name);
        }
        closedir(d);
        for (int i = 0; i < nd; i++) {
            snprintf(sub, sizeof sub, DOCS "/Import Saves/%s", names[i]);
            snprintf(sdest, sizeof sdest, "%s/%s", dest, names[i]);
            char label[300]; snprintf(label, sizeof label, "Import Saves/%s", names[i]);
            int k = import_dir(sub, sdest, label); n += k;
            if (k) rmdir(sub);   // only removes it if now empty
        }
    }
    if (n) ilog("%d save(s) imported", n);
    // Export: mirror current saves
    d = opendir(DOCS "/Export Saves");
    if (d) {   // drop exported files whose save no longer exists
        char gone[64][256]; int ng = 0;
        while ((de = readdir(d)) && ng < 64) {
            const char *fn = de->d_name; int mf = !strncmp(fn, "mf_", 3);
            if (!filenum(mf ? fn + 3 : fn)) continue;
            char src[600]; snprintf(src, sizeof src, SAVEDIR "/%s", fn);
            if (!exists(src)) snprintf(gone[ng++], 256, "%s", fn);
        }
        closedir(d);
        for (int i = 0; i < ng; i++) { char p[600]; snprintf(p, sizeof p, DOCS "/Export Saves/%s", gone[i]); unlink(p); }
    }
    d = opendir(SAVEDIR); int ne = 0;
    if (d) {
        while ((de = readdir(d))) {
            const char *fn = de->d_name; int mf = !strncmp(fn, "mf_", 3);
            if (!filenum(mf ? fn + 3 : fn)) continue;
            char a[600], b[600]; snprintf(a, sizeof a, SAVEDIR "/%s", fn); snprintf(b, sizeof b, DOCS "/Export Saves/%s", fn);
            if (copyf(a, b)) ne++;
        }
        closedir(d);
    }
    LOGI("saves: exported %d file(s)", ne);
    if (g_ilog) { fclose(g_ilog); g_ilog = 0; }
}

__attribute__((constructor)) static void init(void) {
    g_vk = dlopen("libvulkan.so", RTLD_NOW | RTLD_LOCAL);
    for (int i = 0; i < g_nnames; i++) g_real[i] = g_vk ? dlsym(g_vk, g_names[i]) : 0;
    M = calloc(MN, sizeof *M); P = calloc(PN, sizeof *P); C = calloc(CN, sizeof *C); B = calloc(BN, sizeof *B); X = calloc(XN, sizeof *X);
    saves_io();
    reload(1);
    pthread_t th; pthread_create(&th, 0, watcher, 0); pthread_detach(th);
}

// ---------- hooks ----------
static uint64_t fnv(const void *p, size_t n) {
    const uint8_t *b = p; uint64_t h = 0xcbf29ce484222325ULL;
    for (size_t i = 0; i < n; i++) { h ^= b[i]; h *= 0x100000001b3ULL; }
    return h;
}
EXPORT VkResult vkCreateShaderModule(VkDevice d, const VkShaderModuleCreateInfo *ci, const VkAllocationCallbacks *a, VkShaderModule *out) {
    static PFN_vkCreateShaderModule r; if (!r) r = real("vkCreateShaderModule");
    VkResult res = r(d, ci, a, out);
    if (res == VK_SUCCESS && M) {
        uint64_t h = fnv(ci->pCode, ci->codeSize);
        pthread_mutex_lock(&g_mu);
        MEnt *m = mins((uint64_t)*out);
        if (m) { m->hash = h; atomic_store_explicit(&m->key, (uint64_t)*out, memory_order_release); }
        pthread_mutex_unlock(&g_mu);
    }
    return res;
}
static uint64_t modhash(VkShaderModule m) { MEnt *e = mfind((uint64_t)m); return e ? e->hash : 0; }
EXPORT VkResult vkCreateGraphicsPipelines(VkDevice d, VkPipelineCache c, uint32_t n, const VkGraphicsPipelineCreateInfo *ci,
                                          const VkAllocationCallbacks *a, VkPipeline *out) {
    static PFN_vkCreateGraphicsPipelines r; if (!r) r = real("vkCreateGraphicsPipelines");
    VkResult res = r(d, c, n, ci, a, out);
    if (P) for (uint32_t i = 0; i < n; i++) if (out[i]) {
        uint64_t vs = 0, fs = 0;
        for (uint32_t s = 0; s < ci[i].stageCount; s++) {
            if (ci[i].pStages[s].stage == VK_SHADER_STAGE_VERTEX_BIT) vs = modhash(ci[i].pStages[s].module);
            if (ci[i].pStages[s].stage == VK_SHADER_STAGE_FRAGMENT_BIT) fs = modhash(ci[i].pStages[s].module);
        }
        uint32_t vb = 99, vst = 0, vo = 0, vf = 0;
        const VkPipelineVertexInputStateCreateInfo *vi = ci[i].pVertexInputState;
        if (vi) for (uint32_t k = 0; k < vi->vertexAttributeDescriptionCount; k++) {
            const VkVertexInputAttributeDescription *ad = &vi->pVertexAttributeDescriptions[k];
            if (ad->location != 0) continue;
            vb = ad->binding; vo = ad->offset; vf = ad->format;
            for (uint32_t j = 0; j < vi->vertexBindingDescriptionCount; j++)
                if (vi->pVertexBindingDescriptions[j].binding == vb) vst = vi->pVertexBindingDescriptions[j].stride;
        }
        pthread_mutex_lock(&g_mu);
        PEnt *p = pins((uint64_t)out[i]);
        if (p) {
            p->vs = vs; p->fs = fs; p->vbind = vb; p->vstride = vst; p->voff = vo; p->vfmt = vf;
            classify(p);
            atomic_store_explicit(&p->key, (uint64_t)out[i], memory_order_release);
        }
        pthread_mutex_unlock(&g_mu);
    }
    return res;
}
EXPORT VkResult vkBeginCommandBuffer(VkCommandBuffer cb, const VkCommandBufferBeginInfo *bi) {
    static PFN_vkBeginCommandBuffer r; if (!r) r = real("vkBeginCommandBuffer");
    CEnt *c = cget((uint64_t)cb);
    if (c) { c->nrw = 0; c->prw = -1; }
    return r(cb, bi);
}
EXPORT void vkCmdBindPipeline(VkCommandBuffer cb, VkPipelineBindPoint bp, VkPipeline pl) {
    static PFN_vkCmdBindPipeline r; if (!r) r = real("vkCmdBindPipeline");
    if (bp == VK_PIPELINE_BIND_POINT_GRAPHICS) { CEnt *c = cget((uint64_t)cb); if (c) c->gfx = pfind((uint64_t)pl); }
    r(cb, bp, pl);
}

// ---------- vertex positions (to tell health-bar rows apart) ----------
EXPORT VkResult vkAllocateMemory(VkDevice d, const VkMemoryAllocateInfo *ai, const VkAllocationCallbacks *a, VkDeviceMemory *out) {
    static PFN_vkAllocateMemory r; if (!r) r = real("vkAllocateMemory");
    VkResult res = r(d, ai, a, out);
    if (res == VK_SUCCESS && X) {
        pthread_mutex_lock(&g_mu);
        XEnt *x = xins((uint64_t)*out);
        if (x) { x->size = ai->allocationSize; atomic_store(&x->ptr, (char *)0); atomic_store_explicit(&x->key, (uint64_t)*out, memory_order_release); }
        pthread_mutex_unlock(&g_mu);
    }
    return res;
}
EXPORT void vkFreeMemory(VkDevice d, VkDeviceMemory m, const VkAllocationCallbacks *a) {
    static PFN_vkFreeMemory r; if (!r) r = real("vkFreeMemory");
    if (X && m) { XEnt *x = xfind((uint64_t)m); if (x) atomic_store(&x->ptr, (char *)0); }
    r(d, m, a);
}
EXPORT VkResult vkMapMemory(VkDevice d, VkDeviceMemory m, VkDeviceSize off, VkDeviceSize size, VkMemoryMapFlags fl, void **pp) {
    static PFN_vkMapMemory r; if (!r) r = real("vkMapMemory");
    VkResult res = r(d, m, off, size, fl, pp);
    if (res == VK_SUCCESS && X && pp && *pp) {
        XEnt *x = xfind((uint64_t)m);
        if (x) { x->moff = off; x->msize = size == VK_WHOLE_SIZE ? (x->size > off ? x->size - off : 0) : size; atomic_store(&x->ptr, (char *)*pp); }
    }
    return res;
}
EXPORT void vkUnmapMemory(VkDevice d, VkDeviceMemory m) {
    static PFN_vkUnmapMemory r; if (!r) r = real("vkUnmapMemory");
    if (X) { XEnt *x = xfind((uint64_t)m); if (x) atomic_store(&x->ptr, (char *)0); }
    r(d, m);
}
static void bindbuf(VkBuffer b, VkDeviceMemory m, VkDeviceSize off) {
    if (!B) return;
    pthread_mutex_lock(&g_mu);
    BEnt *e = bins((uint64_t)b);
    if (e) { e->mem = (uint64_t)m; e->off = off; atomic_store_explicit(&e->key, (uint64_t)b, memory_order_release); }
    pthread_mutex_unlock(&g_mu);
}
EXPORT VkResult vkBindBufferMemory(VkDevice d, VkBuffer b, VkDeviceMemory m, VkDeviceSize off) {
    static PFN_vkBindBufferMemory r; if (!r) r = real("vkBindBufferMemory");
    VkResult res = r(d, b, m, off);
    if (res == VK_SUCCESS) bindbuf(b, m, off);
    return res;
}
static PFN_vkBindBufferMemory2 r_bbm2, r_bbm2khr;
static void bbm2_rec(uint32_t n, const VkBindBufferMemoryInfo *bi) { for (uint32_t i = 0; i < n; i++) bindbuf(bi[i].buffer, bi[i].memory, bi[i].memoryOffset); }
static VkResult h_bbm2(VkDevice d, uint32_t n, const VkBindBufferMemoryInfo *bi) { VkResult res = r_bbm2(d, n, bi); if (res == VK_SUCCESS) bbm2_rec(n, bi); return res; }
static VkResult h_bbm2khr(VkDevice d, uint32_t n, const VkBindBufferMemoryInfo *bi) { VkResult res = r_bbm2khr(d, n, bi); if (res == VK_SUCCESS) bbm2_rec(n, bi); return res; }
EXPORT void vkCmdBindVertexBuffers(VkCommandBuffer cb, uint32_t first, uint32_t n, const VkBuffer *b, const VkDeviceSize *o) {
    static PFN_vkCmdBindVertexBuffers r; if (!r) r = real("vkCmdBindVertexBuffers");
    CEnt *c = cget((uint64_t)cb);
    if (c) for (uint32_t i = 0; i < n; i++) if (first + i < 4) { c->vb[first + i] = (uint64_t)b[i]; c->vbo[first + i] = o[i]; }
    r(cb, first, n, b, o);
}
EXPORT void vkCmdBindIndexBuffer(VkCommandBuffer cb, VkBuffer b, VkDeviceSize o, VkIndexType t) {
    static PFN_vkCmdBindIndexBuffer r; if (!r) r = real("vkCmdBindIndexBuffer");
    CEnt *c = cget((uint64_t)cb);
    if (c) { c->ib = (uint64_t)b; c->ibo = o; c->ibt = (uint32_t)t; }
    r(cb, b, o, t);
}
// pointer to n bytes at (buffer, offset) if host-mapped, else 0
static const char *bufptr(uint64_t buf, uint64_t off, uint64_t n) {
    if (!buf || !B || !X) return 0;
    BEnt *e = bfind(buf); if (!e || !e->mem) return 0;
    XEnt *x = xfind(e->mem); if (!x) return 0;
    char *p = atomic_load(&x->ptr); if (!p) return 0;
    uint64_t at = e->off + off;
    if (at < x->moff || at + n > x->moff + x->msize) return 0;
    return p + (at - x->moff);
}
static float h2f(uint16_t h) {
    uint32_t s = (h >> 15) & 1, e = (h >> 10) & 31, m = h & 1023; float v;
    if (e == 0) v = ldexpf((float)m, -24); else if (e == 31) v = 0; else v = ldexpf((float)(m | 1024), (int)e - 25);
    return s ? -v : v;
}
static int readpos(uint32_t fmt, const char *p, float *x, float *y) {
    switch (fmt) {
    case VK_FORMAT_R32G32_SFLOAT: case VK_FORMAT_R32G32B32_SFLOAT: case VK_FORMAT_R32G32B32A32_SFLOAT:
        memcpy(x, p, 4); memcpy(y, p + 4, 4); return isfinite(*x) && isfinite(*y);
    case VK_FORMAT_R16G16_SFLOAT: case VK_FORMAT_R16G16B16A16_SFLOAT: {
        uint16_t a, b; memcpy(&a, p, 2); memcpy(&b, p + 2, 2); *x = h2f(a); *y = h2f(b); return 1; }
    case VK_FORMAT_R16G16_SNORM: case VK_FORMAT_R16G16B16A16_SNORM: {
        int16_t a, b; memcpy(&a, p, 2); memcpy(&b, p + 2, 2); *x = a / 32767.f; *y = b / 32767.f; return 1; }
    case VK_FORMAT_R16G16_UNORM: case VK_FORMAT_R16G16B16A16_UNORM: {
        uint16_t a, b; memcpy(&a, p, 2); memcpy(&b, p + 2, 2); *x = a / 65535.f; *y = b / 65535.f; return 1; }
    case VK_FORMAT_R16G16_SINT: case VK_FORMAT_R16G16_SSCALED: case VK_FORMAT_R16G16B16A16_SINT: case VK_FORMAT_R16G16B16A16_SSCALED: {
        int16_t a, b; memcpy(&a, p, 2); memcpy(&b, p + 2, 2); *x = a; *y = b; return 1; }
    case VK_FORMAT_R16G16_UINT: case VK_FORMAT_R16G16_USCALED: case VK_FORMAT_R16G16B16A16_UINT: case VK_FORMAT_R16G16B16A16_USCALED: {
        uint16_t a, b; memcpy(&a, p, 2); memcpy(&b, p + 2, 2); *x = a; *y = b; return 1; }
    }
    return 0;
}
// bounding box of a draw's attribute-0 positions; returns 1 if known
static int bbox(CEnt *c, PEnt *p, char kind, uint32_t cnt, uint32_t first, int32_t voff, float bb[4]) {
    if (p->vbind >= 4 || !p->vfmt || cnt == 0) return 0;
    uint64_t vbuf = c->vb[p->vbind], vbo = c->vbo[p->vbind];
    if (!vbuf) return 0;
    if (cnt > 256) cnt = 256;
    bb[0] = bb[1] = INFINITY; bb[2] = bb[3] = -INFINITY;
    const char *ix = 0; uint32_t isz = c->ibt == VK_INDEX_TYPE_UINT32 ? 4 : c->ibt == VK_INDEX_TYPE_UINT8_EXT ? 1 : 2;
    if (kind == 'x') { ix = bufptr(c->ib, c->ibo + (uint64_t)first * isz, (uint64_t)cnt * isz); if (!ix) return 0; }
    int got = 0;
    for (uint32_t i = 0; i < cnt; i++) {
        int64_t v;
        if (ix) {
            uint32_t id = 0;
            if (isz == 4) memcpy(&id, ix + i * 4, 4); else if (isz == 2) { uint16_t h; memcpy(&h, ix + i * 2, 2); id = h; } else id = (uint8_t)ix[i];
            v = (int64_t)id + voff;
        } else v = (int64_t)first + i;
        if (v < 0) continue;
        uint32_t need = (p->vfmt >= VK_FORMAT_R32G32_SFLOAT) ? 8 : 4;
        const char *vp = bufptr(vbuf, vbo + (uint64_t)v * p->vstride + p->voff, need);
        float x, y;
        if (!vp || !readpos(p->vfmt, vp, &x, &y)) continue;
        if (x < bb[0]) bb[0] = x; if (y < bb[1]) bb[1] = y; if (x > bb[2]) bb[2] = x; if (y > bb[3]) bb[3] = y;
        got++;
    }
    return got > 0;
}

/*
 * Targeting static (Adreno 650): any second health/shield bar piece drawn in a frame can turn the screen to static.
 * The game draws each bar row as background + fill, then repeats the whole set. Rows are told apart by position.
 * Only the first row's fill is kept: the shield (orange) while it lasts; once the shield is gone the game draws
 * only the health row, which then comes first, so the white bar shows.
 */
static int bars_draw(CEnt *c, PEnt *p, char kind, uint32_t cnt, uint32_t first, int32_t voff) {
    float bb[4];
    if (!bbox(c, p, kind, cnt, first, voff, bb)) return 1;   // position unknown: leave it alone
    int i;
    for (i = 0; i < c->nrw; i++)
        if (fabsf(c->rw[i][0] - bb[0]) < .05f && fabsf(c->rw[i][1] - bb[1]) < .05f && fabsf(c->rw[i][2] - bb[3]) < .05f) break;
    if (i == c->nrw) {   // first piece of a new row: its background
        if (c->nrw < 48) { c->rw[i][0] = bb[0]; c->rw[i][1] = bb[1]; c->rw[i][2] = bb[3]; c->rvis[i] = 0; c->rcnt[i] = 1; c->nrw++; c->prw = i; }
        return 0;
    }
    int inrow = c->rcnt[i] + 1;
    if (i != c->prw) c->rvis[i] = 1;                         // came back to this row after another row: the repeat pass
    int repeat = c->rvis[i] || c->rcnt[i] >= 2;
    if (c->rcnt[i] < 255) c->rcnt[i]++;
    c->prw = i;
    return i == 0 && inrow == 2 && !repeat;                  // keep only the first row's fill
}
static inline int gate(VkCommandBuffer cb, char kind, uint32_t cnt, uint32_t first, int32_t voff) {
    CEnt *c = cget((uint64_t)cb);
    if (!c || !c->gfx) return 1;
    uint8_t m = atomic_load_explicit(&c->gfx->mode, memory_order_relaxed);
    if (m == M_NONE) return 1;
    if (m == M_SKIP) return 0;
    if (kind != 'd' && kind != 'x') return 1;
    return bars_draw(c, c->gfx, kind, cnt, first, voff);
}
EXPORT void vkCmdDraw(VkCommandBuffer cb, uint32_t vc, uint32_t ic, uint32_t fv, uint32_t fi) {
    static PFN_vkCmdDraw r; if (!r) r = real("vkCmdDraw");
    if (gate(cb, 'd', vc, fv, 0)) r(cb, vc, ic, fv, fi);
}
EXPORT void vkCmdDrawIndexed(VkCommandBuffer cb, uint32_t xc, uint32_t ic, uint32_t fx, int32_t vo, uint32_t fi) {
    static PFN_vkCmdDrawIndexed r; if (!r) r = real("vkCmdDrawIndexed");
    if (gate(cb, 'x', xc, fx, vo)) r(cb, xc, ic, fx, vo, fi);
}
EXPORT void vkCmdDrawIndirect(VkCommandBuffer cb, VkBuffer b, VkDeviceSize o, uint32_t n, uint32_t s) {
    static PFN_vkCmdDrawIndirect r; if (!r) r = real("vkCmdDrawIndirect");
    if (gate(cb, 'D', n, 0, 0)) r(cb, b, o, n, s);
}
EXPORT void vkCmdDrawIndexedIndirect(VkCommandBuffer cb, VkBuffer b, VkDeviceSize o, uint32_t n, uint32_t s) {
    static PFN_vkCmdDrawIndexedIndirect r; if (!r) r = real("vkCmdDrawIndexedIndirect");
    if (gate(cb, 'X', n, 0, 0)) r(cb, b, o, n, s);
}
static PFN_vkCmdDrawIndirectCount r_dic, r_dic_khr, r_dixc, r_dixc_khr;
static void h_dic(VkCommandBuffer cb, VkBuffer b, VkDeviceSize o, VkBuffer cbuf, VkDeviceSize co, uint32_t m, uint32_t s) { if (gate(cb, 'C', m, 0, 0)) r_dic(cb, b, o, cbuf, co, m, s); }
static void h_dic_khr(VkCommandBuffer cb, VkBuffer b, VkDeviceSize o, VkBuffer cbuf, VkDeviceSize co, uint32_t m, uint32_t s) { if (gate(cb, 'C', m, 0, 0)) r_dic_khr(cb, b, o, cbuf, co, m, s); }
static void h_dixc(VkCommandBuffer cb, VkBuffer b, VkDeviceSize o, VkBuffer cbuf, VkDeviceSize co, uint32_t m, uint32_t s) { if (gate(cb, 'K', m, 0, 0)) r_dixc(cb, b, o, cbuf, co, m, s); }
static void h_dixc_khr(VkCommandBuffer cb, VkBuffer b, VkDeviceSize o, VkBuffer cbuf, VkDeviceSize co, uint32_t m, uint32_t s) { if (gate(cb, 'K', m, 0, 0)) r_dixc_khr(cb, b, o, cbuf, co, m, s); }

// which GPU: decides whether the artifact fixes are on by default
EXPORT VkResult vkCreateDevice(VkPhysicalDevice pd, const VkDeviceCreateInfo *ci, const VkAllocationCallbacks *a, VkDevice *out) {
    static PFN_vkCreateDevice r; if (!r) r = real("vkCreateDevice");
    static PFN_vkGetPhysicalDeviceProperties gp; if (!gp) gp = real("vkGetPhysicalDeviceProperties");
    if (gp && g_gpufix < 0) {
        VkPhysicalDeviceProperties pr; memset(&pr, 0, sizeof pr); gp(pd, &pr);
        g_gpufix = strstr(pr.deviceName, "Adreno") && strstr(pr.deviceName, "650") ? 1 : 0;   // Retroid Pocket Flip 2 / 5 / Mini (SD865)
        LOGI("gpu: %s -> artifact fixes %s by default", pr.deviceName, g_gpufix ? "on" : "off");
        reload(1);
    }
    return r(pd, ci, a, out);
}
static PFN_vkVoidFunction ours(const char *n) {
#define H(x) if (!strcmp(n, #x)) return (PFN_vkVoidFunction)x;
    H(vkCreateShaderModule) H(vkCreateGraphicsPipelines) H(vkCmdBindPipeline)
    H(vkCmdDraw) H(vkCmdDrawIndexed) H(vkCmdDrawIndirect) H(vkCmdDrawIndexedIndirect)
    H(vkAllocateMemory) H(vkFreeMemory) H(vkMapMemory) H(vkUnmapMemory) H(vkBindBufferMemory)
    H(vkCmdBindVertexBuffers) H(vkCmdBindIndexBuffer) H(vkBeginCommandBuffer) H(vkCreateDevice)
#undef H
    return 0;
}
static PFN_vkVoidFunction wrap(const char *n, PFN_vkVoidFunction f) {
    if (!f) return f;
    if (!strcmp(n, "vkBindBufferMemory2")) { r_bbm2 = (PFN_vkBindBufferMemory2)f; return (PFN_vkVoidFunction)h_bbm2; }
    if (!strcmp(n, "vkBindBufferMemory2KHR")) { r_bbm2khr = (PFN_vkBindBufferMemory2)f; return (PFN_vkVoidFunction)h_bbm2khr; }
    if (!strcmp(n, "vkCmdDrawIndirectCount")) { r_dic = (PFN_vkCmdDrawIndirectCount)f; return (PFN_vkVoidFunction)h_dic; }
    if (!strcmp(n, "vkCmdDrawIndirectCountKHR")) { r_dic_khr = (PFN_vkCmdDrawIndirectCount)f; return (PFN_vkVoidFunction)h_dic_khr; }
    if (!strcmp(n, "vkCmdDrawIndexedIndirectCount")) { r_dixc = (PFN_vkCmdDrawIndirectCount)f; return (PFN_vkVoidFunction)h_dixc; }
    if (!strcmp(n, "vkCmdDrawIndexedIndirectCountKHR")) { r_dixc_khr = (PFN_vkCmdDrawIndirectCount)f; return (PFN_vkVoidFunction)h_dixc_khr; }
    return f;
}
EXPORT PFN_vkVoidFunction vkGetDeviceProcAddr(VkDevice d, const char *n) {
    static PFN_vkGetDeviceProcAddr r; if (!r) r = real("vkGetDeviceProcAddr");
    if (!strcmp(n, "vkGetDeviceProcAddr")) return (PFN_vkVoidFunction)vkGetDeviceProcAddr;
    PFN_vkVoidFunction o = ours(n); if (o) return o;
    return wrap(n, r(d, n));
}
EXPORT PFN_vkVoidFunction vkGetInstanceProcAddr(VkInstance in, const char *n) {
    static PFN_vkGetInstanceProcAddr r; if (!r) r = real("vkGetInstanceProcAddr");
    if (!strcmp(n, "vkGetDeviceProcAddr")) return (PFN_vkVoidFunction)vkGetDeviceProcAddr;
    if (!strcmp(n, "vkGetInstanceProcAddr")) return (PFN_vkVoidFunction)vkGetInstanceProcAddr;
    PFN_vkVoidFunction o = ours(n); if (o) return o;
    return wrap(n, r(in, n));
}
