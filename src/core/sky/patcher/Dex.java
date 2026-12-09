package sky.patcher;

import com.android.tools.smali.dexlib2.AccessFlags;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.builder.BuilderInstruction;
import com.android.tools.smali.dexlib2.builder.Label;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.*;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.MethodImplementation;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableFieldReference;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;

import java.util.*;

/**
 * The game-code (classes.dex) changes, made directly on the port's code:
 *  - GameView: no green focus border around the game (setDefaultFocusHighlightEnabled(false))
 *  - MainActivity.onCreate: drop the two calls that start the injected menu/overlay code
 *  - MainActivity.onWindowFocusChanged: redraw after returning to the game, and release stuck controller buttons
 *  - Pads.releasePads: callable from MainActivity
 */
final class Dex {
    static final String GV = "Lcom/nms/port/Keyboard$GameView;", MA = "Lcom/nms/port/MainActivity;", PADS = "Lcom/nms/port/Pads;";

    static byte[] patch(byte[] in) throws Exception {
        DexBackedDexFile dex = new DexBackedDexFile(Opcodes.forDexVersion(39), in);
        DexPool pool = new DexPool(dex.getOpcodes());
        int done = 0;
        for (ClassDef c : dex.getClasses()) {
            String t = c.getType();
            if (!t.equals(GV) && !t.equals(MA) && !t.equals(PADS)) { pool.internClass(c); continue; }
            List<Method> direct = new ArrayList<>(), virt = new ArrayList<>();
            for (Method m : c.getDirectMethods()) {
                Method n = change(m);
                if (n != m) done++;
                direct.add(n);
            }
            for (Method m : c.getVirtualMethods()) {
                Method n = change(m);
                if (n != m) done++;
                virt.add(n);
            }
            pool.internClass(new ImmutableClassDef(t, c.getAccessFlags(), c.getSuperclass(), c.getInterfaces(), c.getSourceFile(),
                c.getAnnotations(), c.getStaticFields(), c.getInstanceFields(), direct, virt));
        }
        if (done != 4) throw new ApkPatcher.PatchException("Game code differs from what the patch expects (" + done + " of 4 places found).");
        MemoryDataStore out = new MemoryDataStore();
        pool.writeTo(out);
        return Arrays.copyOf(out.getBuffer(), out.getSize());
    }

    static Method change(Method m) throws ApkPatcher.PatchException {
        String c = m.getDefiningClass(), n = m.getName(), sig = n + params(m) + m.getReturnType();
        if (c.equals(GV) && sig.equals("<init>(Landroid/content/Context;)V")) return with(m, m.getAccessFlags(), gameView(m.getImplementation()));
        if (c.equals(MA) && sig.equals("onCreate(Landroid/os/Bundle;)V")) return with(m, m.getAccessFlags(), onCreate(m.getImplementation()));
        if (c.equals(MA) && sig.equals("onWindowFocusChanged(Z)V")) return with(m, m.getAccessFlags(), focus(m.getImplementation()));
        if (c.equals(PADS) && sig.equals("releasePads()V")) {
            if ((m.getAccessFlags() & AccessFlags.PRIVATE.getValue()) == 0) throw new ApkPatcher.PatchException("Unexpected game code (Pads).");
            return with(m, m.getAccessFlags() & ~AccessFlags.PRIVATE.getValue(), m.getImplementation());
        }
        return m;
    }

    static String params(Method m) {
        StringBuilder s = new StringBuilder("(");
        for (CharSequence p : m.getParameterTypes()) s.append(p);
        return s.append(")").toString();
    }

    static Method with(Method m, int flags, MethodImplementation impl) {
        return new ImmutableMethod(m.getDefiningClass(), m.getName(), m.getParameters(), m.getReturnType(), flags,
            m.getAnnotations(), m.getHiddenApiRestrictions(), impl);
    }

    static List<Opcode> ops(MethodImplementation impl) {
        List<Opcode> l = new ArrayList<>();
        for (Instruction i : impl.getInstructions()) l.add(i.getOpcode());
        return l;
    }

    static void expect(MethodImplementation impl, String what, Opcode... want) throws ApkPatcher.PatchException {
        if (!ops(impl).equals(Arrays.asList(want))) throw new ApkPatcher.PatchException("Unexpected game code (" + what + ").");
    }

    static ImmutableMethodReference mref(String cls, String name, String ret, String... params) {
        return new ImmutableMethodReference(cls, name, Arrays.asList(params), ret);
    }

    // GameView(Context): setFocusable(true); setFocusableInTouchMode(true);  + setDefaultFocusHighlightEnabled(false)
    static MethodImplementation gameView(MethodImplementation orig) throws ApkPatcher.PatchException {
        expect(orig, "GameView", Opcode.INVOKE_DIRECT, Opcode.CONST_4, Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL, Opcode.RETURN_VOID);
        MutableMethodImplementation im = new MutableMethodImplementation(orig);
        int p0 = im.getRegisterCount() - 2, p1 = p0 + 1;
        im.addInstruction(4, new BuilderInstruction11n(Opcode.CONST_4, p1, 0));
        im.addInstruction(5, new BuilderInstruction35c(Opcode.INVOKE_VIRTUAL, 2, p0, p1, 0, 0, 0,
            mref(GV, "setDefaultFocusHighlightEnabled", "V", "Z")));
        return im;
    }

    // onCreate: the first two calls start injected extras (a mod menu and an overlay); skip them
    static MethodImplementation onCreate(MethodImplementation orig) throws ApkPatcher.PatchException {
        MutableMethodImplementation im = new MutableMethodImplementation(orig);
        List<BuilderInstruction> l = im.getInstructions();
        String[] want = {"Lcom/android/support/Main;->Start(Landroid/content/Context;)V", "Lio/avm/r7/s;->g(Landroid/app/Activity;)V"};
        for (int i = 0; i < 2; i++) {
            Instruction x = l.get(i);
            if (x.getOpcode() != Opcode.INVOKE_STATIC_RANGE || !((ReferenceInstruction) x).getReference().toString().equals(want[i]))
                throw new ApkPatcher.PatchException("Unexpected game code (onCreate).");
        }
        im.removeInstruction(1);
        im.removeInstruction(0);
        return im;
    }

    /*
     * onWindowFocusChanged(boolean has):
     *   super.onWindowFocusChanged(has);
     *   View v = getWindow().getDecorView(); v.invalidate(); v.postInvalidateDelayed(500); v.postInvalidateDelayed(2000);
     *   Pads.releasePads();
     *   if (has) hideBars();
     *   if (running) Keyboard.focus(has);
     */
    static MethodImplementation focus(MethodImplementation orig) throws ApkPatcher.PatchException {
        expect(orig, "onWindowFocusChanged", Opcode.INVOKE_SUPER, Opcode.IF_EQZ, Opcode.INVOKE_DIRECT, Opcode.IGET_BOOLEAN,
            Opcode.IF_EQZ, Opcode.INVOKE_STATIC, Opcode.RETURN_VOID);
        MutableMethodImplementation im = new MutableMethodImplementation(5);
        int v0 = 0, v1 = 1, p0 = 3, p1 = 4;
        String V = "Landroid/view/View;";
        im.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_SUPER, 2, p0, p1, 0, 0, 0, mref("Landroid/app/Activity;", "onWindowFocusChanged", "V", "Z")));
        im.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_VIRTUAL, 1, p0, 0, 0, 0, 0, mref(MA, "getWindow", "Landroid/view/Window;")));
        im.addInstruction(new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, v0));
        im.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_VIRTUAL, 1, v0, 0, 0, 0, 0, mref("Landroid/view/Window;", "getDecorView", V)));
        im.addInstruction(new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, v0));
        im.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_VIRTUAL, 1, v0, 0, 0, 0, 0, mref(V, "invalidate", "V")));
        im.addInstruction(new BuilderInstruction21s(Opcode.CONST_WIDE_16, v1, 500));
        im.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_VIRTUAL, 3, v0, v1, v1 + 1, 0, 0, mref(V, "postInvalidateDelayed", "V", "J")));
        im.addInstruction(new BuilderInstruction21s(Opcode.CONST_WIDE_16, v1, 2000));
        im.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_VIRTUAL, 3, v0, v1, v1 + 1, 0, 0, mref(V, "postInvalidateDelayed", "V", "J")));
        im.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_STATIC, 0, 0, 0, 0, 0, 0, mref(PADS, "releasePads", "V")));
        im.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_DIRECT, 1, p0, 0, 0, 0, 0, mref(MA, "hideBars", "V")));          // 11
        im.addInstruction(new BuilderInstruction22c(Opcode.IGET_BOOLEAN, p0, p0, new ImmutableFieldReference(MA, "running", "Z")));  // 12
        im.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_STATIC, 1, p1, 0, 0, 0, 0, mref("Lcom/nms/port/Keyboard;", "focus", "V", "Z"))); // 13
        im.addInstruction(new BuilderInstruction10x(Opcode.RETURN_VOID));                                                          // 14
        Label end = im.newLabelForIndex(14);
        im.addInstruction(13, new BuilderInstruction21t(Opcode.IF_EQZ, p0, end));      // if (!running) skip focus
        Label afterBars = im.newLabelForIndex(12);
        im.addInstruction(11, new BuilderInstruction21t(Opcode.IF_EQZ, p1, afterBars)); // if (!has) skip hideBars
        return im;
    }
}
