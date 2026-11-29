package com.github.xpenatan.gdx.teavm.backends.android.config.plugins;

import com.github.xpenatan.gdx.teavm.backends.shared.config.plugin.GdxTeaVMPluginConfig;
import com.github.xpenatan.gdx.teavm.backends.shared.config.plugin.TeaVMPluginClasspath;
import com.github.xpenatan.gdx.teavm.backends.shared.config.plugin.compat.TeaVMCCompatibilityTarget;
import com.github.xpenatan.gdx.teavm.backends.shared.config.plugins.ClassResourceTransformer;
import java.net.URL;
import java.util.ArrayList;
import org.teavm.backend.c.TeaVMCHost;
import org.teavm.dependency.AbstractDependencyListener;
import org.teavm.dependency.DependencyAgent;
import org.teavm.dependency.MethodDependency;
import org.teavm.model.CallLocation;
import org.teavm.model.MethodReference;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

public class AndroidPlugin implements TeaVMPlugin {
    private static final MethodReference THREAD_START = new MethodReference(Thread.class, "start", void.class);

    @Override
    public void install(TeaVMHost host) {
        GdxTeaVMPluginConfig config = GdxTeaVMPluginConfig.from(host.getProperties());
        if(!"android".equals(config.nativeBackend)) {
            return;
        }
        TeaVMCHost cHost = host.getExtension(TeaVMCHost.class);
        if(cHost != null) {
            TeaVMCCompatibilityTarget.install(host);
            host.add(new ClassResourceTransformer());
            host.add(new AbstractDependencyListener() {
                @Override
                public void methodReached(DependencyAgent agent, MethodDependency method) {
                    if(THREAD_START.equals(method.getReference())) {
                        agent.getDiagnostics().error(new CallLocation(THREAD_START),
                                "The gdx-teavm Android target does not support Thread.start().");
                    }
                }
            });
            if(config.nativeOutputRoot.isBlank()) {
                return;
            }
            ArrayList<URL> classPathURLs = TeaVMPluginClasspath.getURLs(host.getClassLoader(), config.classpath);
            GdxAndroidTargetWrapper.install(host, config, classPathURLs);
        }
    }
}
