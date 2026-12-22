import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.system.MemoryUtil;

/** P0 GL 4.6 capability probe. Creates a hidden 4.6 core context, checks capabilities, runs a compute shader. */
public final class GlProbe {
    private GlProbe() {}

    private static void fail(String msg) {
        System.out.println("GL_PROBE_FAIL=" + msg);
        System.exit(1);
    }

    public static void main(String[] args) {
        GLFWErrorCallback errorCallback = GLFWErrorCallback.createPrint(System.err);
        GLFWErrorCallback previous = GLFW.glfwSetErrorCallback(errorCallback);
        try {
            if (!GLFW.glfwInit()) fail("glfwInit");
            GLFW.glfwDefaultWindowHints();
            GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
            GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 4);
            GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 6);
            GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE, GLFW.GLFW_OPENGL_CORE_PROFILE);
            GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_FORWARD_COMPAT, GLFW.GLFW_TRUE);
            long window = GLFW.glfwCreateWindow(64, 64, "VoxelHorizon GL probe", 0L, 0L);
            if (window == 0L) fail("glfwCreateWindow(4.6 core)");
            GLFW.glfwMakeContextCurrent(window);
            GL.createCapabilities();

            String version = GL11.glGetString(GL11.GL_VERSION);
            String renderer = GL11.glGetString(GL11.GL_RENDERER);
            String vendor = GL11.glGetString(GL11.GL_VENDOR);
            String glsl = GL11.glGetString(GL20.GL_SHADING_LANGUAGE_VERSION);
            System.out.println("GL_VERSION=" + version);
            System.out.println("GL_RENDERER=" + renderer);
            System.out.println("GL_VENDOR=" + vendor);
            System.out.println("GLSL=" + glsl);
            System.out.println("GLFW_CONTEXT_VERSION=" + GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_CONTEXT_VERSION_MAJOR) + "." + GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_CONTEXT_VERSION_MINOR));
            System.out.println("GLFW_OPENGL_PROFILE=" + GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_OPENGL_PROFILE));
            System.out.println("GLFW_VISIBLE=" + GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_VISIBLE));

            GLCapabilities caps = GL.getCapabilities();
            System.out.println("EXT_ARB_compute_shader=" + caps.GL_ARB_compute_shader);
            System.out.println("EXT_ARB_shader_storage_buffer_object=" + caps.GL_ARB_shader_storage_buffer_object);
            System.out.println("EXT_ARB_indirect_parameters=" + caps.GL_ARB_indirect_parameters);
            System.out.println("EXT_ARB_multi_draw_indirect=" + caps.GL_ARB_multi_draw_indirect);
            System.out.println("EXT_ARB_sparse_buffer=" + caps.GL_ARB_sparse_buffer);
            System.out.println("EXT_ARB_gpu_shader_int64=" + caps.GL_ARB_gpu_shader_int64);
            System.out.println("EXT_KHR_shader_subgroup=" + caps.GL_KHR_shader_subgroup);
            System.out.println("EXT_NVX_gpu_memory_info=" + caps.GL_NVX_gpu_memory_info);
            System.out.println("EXT_ARB_direct_state_access=" + caps.GL_ARB_direct_state_access);
            System.out.println("EXT_NV_mesh_shader=" + caps.GL_NV_mesh_shader);
            System.out.println("EXT_NV_fragment_shader_barycentric=" + caps.GL_NV_fragment_shader_barycentric);

            boolean required = caps.GL_ARB_compute_shader
                    && caps.GL_ARB_shader_storage_buffer_object
                    && caps.GL_ARB_indirect_parameters
                    && caps.GL_ARB_multi_draw_indirect
                    && caps.GL_ARB_sparse_buffer
                    && caps.GL_ARB_gpu_shader_int64
                    && caps.GL_KHR_shader_subgroup
                    && caps.GL_NVX_gpu_memory_info
                    && caps.GL_ARB_direct_state_access;
            System.out.println("REQUIRED_EXTS_OK=" + required);

            // Real compute shader + SSBO round trip proves the GL 4.6 path, not just the extension string.
            String source = "#version 460 core\n"
                    + "layout(local_size_x = 64) in;\n"
                    + "layout(binding = 0) buffer Out { uint data[]; };\n"
                    + "void main() { uint i = gl_GlobalInvocationID.x; data[i] = i * 3u + 1u; }\n";
            int shader = GL20.glCreateShader(GL43C.GL_COMPUTE_SHADER);
            GL20.glShaderSource(shader, source);
            GL20.glCompileShader(shader);
            int compiled = GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS);
            String log = GL20.glGetShaderInfoLog(shader);
            System.out.println("COMPUTE_SHADER_COMPILED=" + (compiled == 1));
            if (compiled != 1) fail("compute shader compile: " + log);

            int program = GL20.glCreateProgram();
            GL20.glAttachShader(program, shader);
            GL20.glLinkProgram(program);
            int linked = GL20.glGetProgrami(program, GL20.GL_LINK_STATUS);
            System.out.println("COMPUTE_PROGRAM_LINKED=" + (linked == 1));
            if (linked != 1) fail("program link: " + GL20.glGetProgramInfoLog(program));

            int count = 64;
            int buffer = GL15.glGenBuffers();
            GL15.glBindBuffer(GL43C.GL_SHADER_STORAGE_BUFFER, buffer);
            ByteBuffer zeros = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder());
            for (int i = 0; i < count; i++) zeros.putInt(i * 4, 0);
            GL15.glBufferData(GL43C.GL_SHADER_STORAGE_BUFFER, zeros, GL15.GL_DYNAMIC_DRAW);
            GL43C.glBindBufferBase(GL43C.GL_SHADER_STORAGE_BUFFER, 0, buffer);
            GL20.glUseProgram(program);
            GL43C.glDispatchCompute(count / 64, 1, 1);
            GL43C.glMemoryBarrier(GL43C.GL_SHADER_STORAGE_BARRIER_BIT);
            GL20.glUseProgram(0);

            ByteBuffer result = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder());
            GL15.glGetBufferSubData(GL43C.GL_SHADER_STORAGE_BUFFER, 0, result);
            boolean verified = true;
            for (int i = 0; i < count; i++) {
                if (result.getInt(i * 4) != i * 3 + 1) {
                    verified = false;
                    break;
                }
            }
            System.out.println("COMPUTE_DISPATCH_VERIFIED=" + verified);
            if (!verified) fail("compute dispatch readback mismatch");

            System.out.println("GL_PROBE_OK=" + (required && verified));
            GL15.glDeleteBuffers(buffer);
            GL20.glDeleteProgram(program);
            GL20.glDeleteShader(shader);
            GLFW.glfwDestroyWindow(window);
            GLFW.glfwTerminate();
            System.exit(required && verified ? 0 : 1);
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        } finally {
            GLFW.glfwSetErrorCallback(previous);
            errorCallback.free();
        }
    }
}
