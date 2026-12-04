package com.badlogic.gdx.tests;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.tests.utils.GdxTest;
import java.util.ArrayList;

public class TeaVMGdxTests {
    public static TeaVMInstancer[] getTestList() {
        ArrayList<TeaVMInstancer> tests = new ArrayList<>();
        UpstreamCatalog.addTests(tests);
        return tests.toArray(new TeaVMInstancer[0]);
    }

    static void add(ArrayList<TeaVMInstancer> tests, String name, GdxRunnable factory) {
        tests.add(new TeaVMInstancer() {
            public String getSimpleName() { return name; }
            public GdxTest instance() { return new GdxTestWrapper(factory.run()); }
        });
    }

    public interface GdxRunnable {
        ApplicationListener run();
    }

    public abstract static class TeaVMInstancer implements AbstractTestWrapper.Instancer {
        private String name;

        public String getSimpleName() {
            if(name == null) name = instance().toString();
            return name;
        }
    }

    public static class GdxTestWrapper extends GdxTest {
        private ApplicationListener applicationListener;
        String className;

        public GdxTestWrapper(ApplicationListener applicationListener) {
            this.applicationListener = applicationListener;
            className = applicationListener.getClass().getSimpleName();
        }

        public void create() {
            applicationListener.create();
        }

        public void resume() {
            applicationListener.resume();
        }

        public void render() {
            applicationListener.render();
        }

        public void resize(int width, int height) {
            applicationListener.resize(width, height);
        }

        public void pause() {
            applicationListener.pause();
        }

        public void dispose() {
            applicationListener.dispose();
        }

        @Override
        public String toString() {
            return className;
        }
    }
}
