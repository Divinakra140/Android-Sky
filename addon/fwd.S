.text
.globl vkQueueSubmit
.type vkQueueSubmit,%function
vkQueueSubmit:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #296]
  br x16
.globl vkCmdExecuteCommands
.type vkCmdExecuteCommands,%function
vkCmdExecuteCommands:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #664]
  br x16
.globl vkCmdSetViewport
.type vkCmdSetViewport,%function
vkCmdSetViewport:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #744]
  br x16
.globl vkCmdSetScissor
.type vkCmdSetScissor,%function
vkCmdSetScissor:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #752]
  br x16
.globl vkCmdBindDescriptorSets
.type vkCmdBindDescriptorSets,%function
vkCmdBindDescriptorSets:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #616]
  br x16
.globl vkCmdPushConstants
.type vkCmdPushConstants,%function
vkCmdPushConstants:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #632]
  br x16
.globl vkCreateComputePipelines
.type vkCreateComputePipelines,%function
vkCreateComputePipelines:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #8]
  br x16
.globl vkCmdDispatch
.type vkCmdDispatch,%function
vkCmdDispatch:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #640]
  br x16
.globl vkCmdDispatchIndirect
.type vkCmdDispatchIndirect,%function
vkCmdDispatchIndirect:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #808]
  br x16
.globl vkCreatePipelineCache
.type vkCreatePipelineCache,%function
vkCreatePipelineCache:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #16]
  br x16
.globl vkCreateInstance
.type vkCreateInstance,%function
vkCreateInstance:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #32]
  br x16
.globl vkEnumeratePhysicalDevices
.type vkEnumeratePhysicalDevices,%function
vkEnumeratePhysicalDevices:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #40]
  br x16
.globl vkGetPhysicalDeviceProperties
.type vkGetPhysicalDeviceProperties,%function
vkGetPhysicalDeviceProperties:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #48]
  br x16
.globl vkDestroyInstance
.type vkDestroyInstance,%function
vkDestroyInstance:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #56]
  br x16
.globl vkGetPhysicalDeviceProperties2
.type vkGetPhysicalDeviceProperties2,%function
vkGetPhysicalDeviceProperties2:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #64]
  br x16
.globl vkGetPhysicalDeviceQueueFamilyProperties
.type vkGetPhysicalDeviceQueueFamilyProperties,%function
vkGetPhysicalDeviceQueueFamilyProperties:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #72]
  br x16
.globl vkGetPhysicalDeviceFeatures
.type vkGetPhysicalDeviceFeatures,%function
vkGetPhysicalDeviceFeatures:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #80]
  br x16
.globl vkGetPhysicalDeviceFeatures2
.type vkGetPhysicalDeviceFeatures2,%function
vkGetPhysicalDeviceFeatures2:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #88]
  br x16
.globl vkEnumerateDeviceExtensionProperties
.type vkEnumerateDeviceExtensionProperties,%function
vkEnumerateDeviceExtensionProperties:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #96]
  br x16
.globl vkGetDeviceQueue
.type vkGetDeviceQueue,%function
vkGetDeviceQueue:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #112]
  br x16
.globl vkGetPhysicalDeviceMemoryProperties
.type vkGetPhysicalDeviceMemoryProperties,%function
vkGetPhysicalDeviceMemoryProperties:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #128]
  br x16
.globl vkMergePipelineCaches
.type vkMergePipelineCaches,%function
vkMergePipelineCaches:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #136]
  br x16
.globl vkDestroyPipelineCache
.type vkDestroyPipelineCache,%function
vkDestroyPipelineCache:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #144]
  br x16
.globl vkEnumerateInstanceLayerProperties
.type vkEnumerateInstanceLayerProperties,%function
vkEnumerateInstanceLayerProperties:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #152]
  br x16
.globl vkEnumerateInstanceExtensionProperties
.type vkEnumerateInstanceExtensionProperties,%function
vkEnumerateInstanceExtensionProperties:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #160]
  br x16
.globl vkGetPipelineCacheData
.type vkGetPipelineCacheData,%function
vkGetPipelineCacheData:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #168]
  br x16
.globl vkGetPhysicalDeviceFormatProperties
.type vkGetPhysicalDeviceFormatProperties,%function
vkGetPhysicalDeviceFormatProperties:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #176]
  br x16
.globl vkWaitForFences
.type vkWaitForFences,%function
vkWaitForFences:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #184]
  br x16
.globl vkDestroyCommandPool
.type vkDestroyCommandPool,%function
vkDestroyCommandPool:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #192]
  br x16
.globl vkCreateCommandPool
.type vkCreateCommandPool,%function
vkCreateCommandPool:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #200]
  br x16
.globl vkAllocateCommandBuffers
.type vkAllocateCommandBuffers,%function
vkAllocateCommandBuffers:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #208]
  br x16
.globl vkDestroyDescriptorPool
.type vkDestroyDescriptorPool,%function
vkDestroyDescriptorPool:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #216]
  br x16
.globl vkResetDescriptorPool
.type vkResetDescriptorPool,%function
vkResetDescriptorPool:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #224]
  br x16
.globl vkCreateFence
.type vkCreateFence,%function
vkCreateFence:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #232]
  br x16
.globl vkCreateDescriptorPool
.type vkCreateDescriptorPool,%function
vkCreateDescriptorPool:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #248]
  br x16
.globl vkAllocateDescriptorSets
.type vkAllocateDescriptorSets,%function
vkAllocateDescriptorSets:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #256]
  br x16
.globl vkEndCommandBuffer
.type vkEndCommandBuffer,%function
vkEndCommandBuffer:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #264]
  br x16
.globl vkResetCommandPool
.type vkResetCommandPool,%function
vkResetCommandPool:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #272]
  br x16
.globl vkTrimCommandPool
.type vkTrimCommandPool,%function
vkTrimCommandPool:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #280]
  br x16
.globl vkQueuePresentKHR
.type vkQueuePresentKHR,%function
vkQueuePresentKHR:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #288]
  br x16
.globl vkDestroySurfaceKHR
.type vkDestroySurfaceKHR,%function
vkDestroySurfaceKHR:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #304]
  br x16
.globl vkQueueWaitIdle
.type vkQueueWaitIdle,%function
vkQueueWaitIdle:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #312]
  br x16
.globl vkDestroySemaphore
.type vkDestroySemaphore,%function
vkDestroySemaphore:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #320]
  br x16
.globl vkDestroySwapchainKHR
.type vkDestroySwapchainKHR,%function
vkDestroySwapchainKHR:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #328]
  br x16
.globl vkGetPhysicalDeviceSurfaceCapabilitiesKHR
.type vkGetPhysicalDeviceSurfaceCapabilitiesKHR,%function
vkGetPhysicalDeviceSurfaceCapabilitiesKHR:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #336]
  br x16
.globl vkGetPhysicalDeviceSurfaceFormatsKHR
.type vkGetPhysicalDeviceSurfaceFormatsKHR,%function
vkGetPhysicalDeviceSurfaceFormatsKHR:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #344]
  br x16
.globl vkCreateAndroidSurfaceKHR
.type vkCreateAndroidSurfaceKHR,%function
vkCreateAndroidSurfaceKHR:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #352]
  br x16
.globl vkGetPhysicalDeviceSurfaceSupportKHR
.type vkGetPhysicalDeviceSurfaceSupportKHR,%function
vkGetPhysicalDeviceSurfaceSupportKHR:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #360]
  br x16
.globl vkCreateSwapchainKHR
.type vkCreateSwapchainKHR,%function
vkCreateSwapchainKHR:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #368]
  br x16
.globl vkGetSwapchainImagesKHR
.type vkGetSwapchainImagesKHR,%function
vkGetSwapchainImagesKHR:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #376]
  br x16
.globl vkCreateSemaphore
.type vkCreateSemaphore,%function
vkCreateSemaphore:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #384]
  br x16
.globl vkAcquireNextImageKHR
.type vkAcquireNextImageKHR,%function
vkAcquireNextImageKHR:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #392]
  br x16
.globl vkResetFences
.type vkResetFences,%function
vkResetFences:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #400]
  br x16
.globl vkDestroyBufferView
.type vkDestroyBufferView,%function
vkDestroyBufferView:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #408]
  br x16
.globl vkDestroyFramebuffer
.type vkDestroyFramebuffer,%function
vkDestroyFramebuffer:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #416]
  br x16
.globl vkDestroyImageView
.type vkDestroyImageView,%function
vkDestroyImageView:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #424]
  br x16
.globl vkDestroySampler
.type vkDestroySampler,%function
vkDestroySampler:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #432]
  br x16
.globl vkDestroyPipelineLayout
.type vkDestroyPipelineLayout,%function
vkDestroyPipelineLayout:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #440]
  br x16
.globl vkDestroyPipeline
.type vkDestroyPipeline,%function
vkDestroyPipeline:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #448]
  br x16
.globl vkDestroyShaderModule
.type vkDestroyShaderModule,%function
vkDestroyShaderModule:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #456]
  br x16
.globl vkDestroyDescriptorSetLayout
.type vkDestroyDescriptorSetLayout,%function
vkDestroyDescriptorSetLayout:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #464]
  br x16
.globl vkDestroyImage
.type vkDestroyImage,%function
vkDestroyImage:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #472]
  br x16
.globl vkCmdFillBuffer
.type vkCmdFillBuffer,%function
vkCmdFillBuffer:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #480]
  br x16
.globl vkCmdPipelineBarrier
.type vkCmdPipelineBarrier,%function
vkCmdPipelineBarrier:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #488]
  br x16
.globl vkCreateImageView
.type vkCreateImageView,%function
vkCreateImageView:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #496]
  br x16
.globl vkGetPhysicalDeviceFormatProperties2
.type vkGetPhysicalDeviceFormatProperties2,%function
vkGetPhysicalDeviceFormatProperties2:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #504]
  br x16
.globl vkCreateImage
.type vkCreateImage,%function
vkCreateImage:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #512]
  br x16
.globl vkCmdClearDepthStencilImage
.type vkCmdClearDepthStencilImage,%function
vkCmdClearDepthStencilImage:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #520]
  br x16
.globl vkCmdClearColorImage
.type vkCmdClearColorImage,%function
vkCmdClearColorImage:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #528]
  br x16
.globl vkCmdCopyBufferToImage
.type vkCmdCopyBufferToImage,%function
vkCmdCopyBufferToImage:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #536]
  br x16
.globl vkCmdCopyImageToBuffer
.type vkCmdCopyImageToBuffer,%function
vkCmdCopyImageToBuffer:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #544]
  br x16
.globl vkCmdCopyBuffer
.type vkCmdCopyBuffer,%function
vkCmdCopyBuffer:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #552]
  br x16
.globl vkCreateSampler
.type vkCreateSampler,%function
vkCreateSampler:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #560]
  br x16
.globl vkCreateBufferView
.type vkCreateBufferView,%function
vkCreateBufferView:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #568]
  br x16
.globl vkCreateDescriptorSetLayout
.type vkCreateDescriptorSetLayout,%function
vkCreateDescriptorSetLayout:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #576]
  br x16
.globl vkCreatePipelineLayout
.type vkCreatePipelineLayout,%function
vkCreatePipelineLayout:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #584]
  br x16
.globl vkCreateRenderPass
.type vkCreateRenderPass,%function
vkCreateRenderPass:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #600]
  br x16
.globl vkCmdResetQueryPool
.type vkCmdResetQueryPool,%function
vkCmdResetQueryPool:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #608]
  br x16
.globl vkCmdCopyImage
.type vkCmdCopyImage,%function
vkCmdCopyImage:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #648]
  br x16
.globl vkCmdBeginRenderPass
.type vkCmdBeginRenderPass,%function
vkCmdBeginRenderPass:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #656]
  br x16
.globl vkCmdEndRenderPass
.type vkCmdEndRenderPass,%function
vkCmdEndRenderPass:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #672]
  br x16
.globl vkCmdCopyQueryPoolResults
.type vkCmdCopyQueryPoolResults,%function
vkCmdCopyQueryPoolResults:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #680]
  br x16
.globl vkCreateFramebuffer
.type vkCreateFramebuffer,%function
vkCreateFramebuffer:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #688]
  br x16
.globl vkCmdEndQuery
.type vkCmdEndQuery,%function
vkCmdEndQuery:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #696]
  br x16
.globl vkCmdBeginQuery
.type vkCmdBeginQuery,%function
vkCmdBeginQuery:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #704]
  br x16
.globl vkCreateQueryPool
.type vkCreateQueryPool,%function
vkCreateQueryPool:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #712]
  br x16
.globl vkCmdSetDepthBias
.type vkCmdSetDepthBias,%function
vkCmdSetDepthBias:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #720]
  br x16
.globl vkCmdSetStencilReference
.type vkCmdSetStencilReference,%function
vkCmdSetStencilReference:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #728]
  br x16
.globl vkCmdSetBlendConstants
.type vkCmdSetBlendConstants,%function
vkCmdSetBlendConstants:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #736]
  br x16
.globl vkCmdBlitImage
.type vkCmdBlitImage,%function
vkCmdBlitImage:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #800]
  br x16
.globl vkUpdateDescriptorSets
.type vkUpdateDescriptorSets,%function
vkUpdateDescriptorSets:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #824]
  br x16
.globl vkCreateBuffer
.type vkCreateBuffer,%function
vkCreateBuffer:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #832]
  br x16
.globl vkGetBufferMemoryRequirements
.type vkGetBufferMemoryRequirements,%function
vkGetBufferMemoryRequirements:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #840]
  br x16
.globl vkDestroyBuffer
.type vkDestroyBuffer,%function
vkDestroyBuffer:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #848]
  br x16
.globl vkGetImageMemoryRequirements
.type vkGetImageMemoryRequirements,%function
vkGetImageMemoryRequirements:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #856]
  br x16
.globl vkCmdWriteTimestamp
.type vkCmdWriteTimestamp,%function
vkCmdWriteTimestamp:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #864]
  br x16
.globl vkGetQueryPoolResults
.type vkGetQueryPoolResults,%function
vkGetQueryPoolResults:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #872]
  br x16
.globl vkFreeDescriptorSets
.type vkFreeDescriptorSets,%function
vkFreeDescriptorSets:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #880]
  br x16
.globl vkCmdUpdateBuffer
.type vkCmdUpdateBuffer,%function
vkCmdUpdateBuffer:
  adrp x16, g_real
  add x16, x16, :lo12:g_real
  ldr x16, [x16, #888]
  br x16
.section .data.rel.ro,"aw"
.globl g_names
.p2align 3
g_names:
  .quad s_0
  .quad s_1
  .quad s_2
  .quad s_3
  .quad s_4
  .quad s_5
  .quad s_6
  .quad s_7
  .quad s_8
  .quad s_9
  .quad s_10
  .quad s_11
  .quad s_12
  .quad s_13
  .quad s_14
  .quad s_15
  .quad s_16
  .quad s_17
  .quad s_18
  .quad s_19
  .quad s_20
  .quad s_21
  .quad s_22
  .quad s_23
  .quad s_24
  .quad s_25
  .quad s_26
  .quad s_27
  .quad s_28
  .quad s_29
  .quad s_30
  .quad s_31
  .quad s_32
  .quad s_33
  .quad s_34
  .quad s_35
  .quad s_36
  .quad s_37
  .quad s_38
  .quad s_39
  .quad s_40
  .quad s_41
  .quad s_42
  .quad s_43
  .quad s_44
  .quad s_45
  .quad s_46
  .quad s_47
  .quad s_48
  .quad s_49
  .quad s_50
  .quad s_51
  .quad s_52
  .quad s_53
  .quad s_54
  .quad s_55
  .quad s_56
  .quad s_57
  .quad s_58
  .quad s_59
  .quad s_60
  .quad s_61
  .quad s_62
  .quad s_63
  .quad s_64
  .quad s_65
  .quad s_66
  .quad s_67
  .quad s_68
  .quad s_69
  .quad s_70
  .quad s_71
  .quad s_72
  .quad s_73
  .quad s_74
  .quad s_75
  .quad s_76
  .quad s_77
  .quad s_78
  .quad s_79
  .quad s_80
  .quad s_81
  .quad s_82
  .quad s_83
  .quad s_84
  .quad s_85
  .quad s_86
  .quad s_87
  .quad s_88
  .quad s_89
  .quad s_90
  .quad s_91
  .quad s_92
  .quad s_93
  .quad s_94
  .quad s_95
  .quad s_96
  .quad s_97
  .quad s_98
  .quad s_99
  .quad s_100
  .quad s_101
  .quad s_102
  .quad s_103
  .quad s_104
  .quad s_105
  .quad s_106
  .quad s_107
  .quad s_108
  .quad s_109
  .quad s_110
  .quad s_111
.globl g_nnames
.p2align 2
g_nnames: .word 112
.section .rodata
s_0: .asciz "vkCreateGraphicsPipelines"
s_1: .asciz "vkCreateComputePipelines"
s_2: .asciz "vkCreatePipelineCache"
s_3: .asciz "vkGetInstanceProcAddr"
s_4: .asciz "vkCreateInstance"
s_5: .asciz "vkEnumeratePhysicalDevices"
s_6: .asciz "vkGetPhysicalDeviceProperties"
s_7: .asciz "vkDestroyInstance"
s_8: .asciz "vkGetPhysicalDeviceProperties2"
s_9: .asciz "vkGetPhysicalDeviceQueueFamilyProperties"
s_10: .asciz "vkGetPhysicalDeviceFeatures"
s_11: .asciz "vkGetPhysicalDeviceFeatures2"
s_12: .asciz "vkEnumerateDeviceExtensionProperties"
s_13: .asciz "vkCreateDevice"
s_14: .asciz "vkGetDeviceQueue"
s_15: .asciz "vkGetDeviceProcAddr"
s_16: .asciz "vkGetPhysicalDeviceMemoryProperties"
s_17: .asciz "vkMergePipelineCaches"
s_18: .asciz "vkDestroyPipelineCache"
s_19: .asciz "vkEnumerateInstanceLayerProperties"
s_20: .asciz "vkEnumerateInstanceExtensionProperties"
s_21: .asciz "vkGetPipelineCacheData"
s_22: .asciz "vkGetPhysicalDeviceFormatProperties"
s_23: .asciz "vkWaitForFences"
s_24: .asciz "vkDestroyCommandPool"
s_25: .asciz "vkCreateCommandPool"
s_26: .asciz "vkAllocateCommandBuffers"
s_27: .asciz "vkDestroyDescriptorPool"
s_28: .asciz "vkResetDescriptorPool"
s_29: .asciz "vkCreateFence"
s_30: .asciz "vkBeginCommandBuffer"
s_31: .asciz "vkCreateDescriptorPool"
s_32: .asciz "vkAllocateDescriptorSets"
s_33: .asciz "vkEndCommandBuffer"
s_34: .asciz "vkResetCommandPool"
s_35: .asciz "vkTrimCommandPool"
s_36: .asciz "vkQueuePresentKHR"
s_37: .asciz "vkQueueSubmit"
s_38: .asciz "vkDestroySurfaceKHR"
s_39: .asciz "vkQueueWaitIdle"
s_40: .asciz "vkDestroySemaphore"
s_41: .asciz "vkDestroySwapchainKHR"
s_42: .asciz "vkGetPhysicalDeviceSurfaceCapabilitiesKHR"
s_43: .asciz "vkGetPhysicalDeviceSurfaceFormatsKHR"
s_44: .asciz "vkCreateAndroidSurfaceKHR"
s_45: .asciz "vkGetPhysicalDeviceSurfaceSupportKHR"
s_46: .asciz "vkCreateSwapchainKHR"
s_47: .asciz "vkGetSwapchainImagesKHR"
s_48: .asciz "vkCreateSemaphore"
s_49: .asciz "vkAcquireNextImageKHR"
s_50: .asciz "vkResetFences"
s_51: .asciz "vkDestroyBufferView"
s_52: .asciz "vkDestroyFramebuffer"
s_53: .asciz "vkDestroyImageView"
s_54: .asciz "vkDestroySampler"
s_55: .asciz "vkDestroyPipelineLayout"
s_56: .asciz "vkDestroyPipeline"
s_57: .asciz "vkDestroyShaderModule"
s_58: .asciz "vkDestroyDescriptorSetLayout"
s_59: .asciz "vkDestroyImage"
s_60: .asciz "vkCmdFillBuffer"
s_61: .asciz "vkCmdPipelineBarrier"
s_62: .asciz "vkCreateImageView"
s_63: .asciz "vkGetPhysicalDeviceFormatProperties2"
s_64: .asciz "vkCreateImage"
s_65: .asciz "vkCmdClearDepthStencilImage"
s_66: .asciz "vkCmdClearColorImage"
s_67: .asciz "vkCmdCopyBufferToImage"
s_68: .asciz "vkCmdCopyImageToBuffer"
s_69: .asciz "vkCmdCopyBuffer"
s_70: .asciz "vkCreateSampler"
s_71: .asciz "vkCreateBufferView"
s_72: .asciz "vkCreateDescriptorSetLayout"
s_73: .asciz "vkCreatePipelineLayout"
s_74: .asciz "vkCreateShaderModule"
s_75: .asciz "vkCreateRenderPass"
s_76: .asciz "vkCmdResetQueryPool"
s_77: .asciz "vkCmdBindDescriptorSets"
s_78: .asciz "vkCmdBindPipeline"
s_79: .asciz "vkCmdPushConstants"
s_80: .asciz "vkCmdDispatch"
s_81: .asciz "vkCmdCopyImage"
s_82: .asciz "vkCmdBeginRenderPass"
s_83: .asciz "vkCmdExecuteCommands"
s_84: .asciz "vkCmdEndRenderPass"
s_85: .asciz "vkCmdCopyQueryPoolResults"
s_86: .asciz "vkCreateFramebuffer"
s_87: .asciz "vkCmdEndQuery"
s_88: .asciz "vkCmdBeginQuery"
s_89: .asciz "vkCreateQueryPool"
s_90: .asciz "vkCmdSetDepthBias"
s_91: .asciz "vkCmdSetStencilReference"
s_92: .asciz "vkCmdSetBlendConstants"
s_93: .asciz "vkCmdSetViewport"
s_94: .asciz "vkCmdSetScissor"
s_95: .asciz "vkCmdDraw"
s_96: .asciz "vkCmdBindIndexBuffer"
s_97: .asciz "vkCmdDrawIndexed"
s_98: .asciz "vkCmdDrawIndirect"
s_99: .asciz "vkCmdDrawIndexedIndirect"
s_100: .asciz "vkCmdBlitImage"
s_101: .asciz "vkCmdDispatchIndirect"
s_102: .asciz "vkCmdBindVertexBuffers"
s_103: .asciz "vkUpdateDescriptorSets"
s_104: .asciz "vkCreateBuffer"
s_105: .asciz "vkGetBufferMemoryRequirements"
s_106: .asciz "vkDestroyBuffer"
s_107: .asciz "vkGetImageMemoryRequirements"
s_108: .asciz "vkCmdWriteTimestamp"
s_109: .asciz "vkGetQueryPoolResults"
s_110: .asciz "vkFreeDescriptorSets"
s_111: .asciz "vkCmdUpdateBuffer"
