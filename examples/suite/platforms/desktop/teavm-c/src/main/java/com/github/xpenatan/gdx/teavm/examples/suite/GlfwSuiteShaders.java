package com.github.xpenatan.gdx.teavm.examples.suite;

import com.github.xpenatan.gdx.teavm.backends.glfw.GLFWWindow;
import com.github.xpenatan.gdx.teavm.backends.glfw.graphics.gl.GLFWGL32;
import com.github.xpenatan.gdx.teavm.backends.glfw.graphics.gl.GLFWGLGraphics;
import java.nio.IntBuffer;
import java.util.regex.Pattern;

/** Lets libGDX's GL2 shaders share the suite's core profile with examples that use GLSL 330. */
final class GlfwSuiteShaders extends GLFWGL32 {
    // A GLSL version directive may follow whitespace and comments.
    private static final Pattern VERSION_DIRECTIVE = Pattern.compile(
            "(?:\\s|//[^\\r\\n]*|/\\*.*?\\*/)*#\\s*version\\b", Pattern.DOTALL);
    private static final String HEADER = "#version 330 core\n#define texture2D texture\n#define textureCube texture\n";
    private static final String VERTEX_HEADER = HEADER + "#define attribute in\n#define varying out\n";
    private static final String FRAGMENT_HEADER = HEADER
            + "#define varying in\n#define gl_FragColor suiteFragColor\nout vec4 suiteFragColor;\n";

    static GLFWGLGraphics createGraphics(GLFWWindow window) {
        var graphics = new GLFWGLGraphics(window);
        var gl = new GlfwSuiteShaders();
        graphics.setGL20(gl);
        graphics.setGL30(gl);
        return graphics;
    }

    @Override
    public void glShaderSource(int shader, String source) {
        if(!VERSION_DIRECTIVE.matcher(source).lookingAt()) {
            var type = IntBuffer.allocate(1);
            glGetShaderiv(shader, GL_SHADER_TYPE, type);
            switch(type.get(0)) {
                case GL_VERTEX_SHADER -> source = VERTEX_HEADER + source;
                case GL_FRAGMENT_SHADER -> source = FRAGMENT_HEADER + source;
            }
        }
        super.glShaderSource(shader, source);
    }
}
