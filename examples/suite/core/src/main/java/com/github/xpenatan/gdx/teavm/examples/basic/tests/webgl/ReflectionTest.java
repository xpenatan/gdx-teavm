package com.github.xpenatan.gdx.teavm.examples.basic.tests.webgl;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.github.xpenatan.gdx.teavm.examples.shared.ExampleCheck;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.reflect.ArrayReflection;
import com.badlogic.gdx.utils.reflect.ClassReflection;
import com.badlogic.gdx.utils.reflect.Constructor;
import com.badlogic.gdx.utils.reflect.Field;
import com.badlogic.gdx.utils.reflect.Method;

public class ReflectionTest extends ApplicationAdapter implements ExampleCheck {
    private Exception failure;

    @Override
    public boolean checkComplete() {
        if(failure != null) throw new IllegalStateException("Reflection check failed", failure);
        return true;
    }

    String message = "";
    BitmapFont font;
    SpriteBatch batch;

    @Override
    public void create () {
        font = new BitmapFont();
        batch = new SpriteBatch();

        try {
            Vector2 vector2 = new Vector2();
            vector2.x = 10;
            Gdx.app.log("ReflectionTest", "vector2: " + vector2);
            Field fx = ClassReflection.getField(Vector2.class, "x");
            Gdx.app.log("ReflectionTest", "fx: " + fx);
            float x = (float)fx.get(vector2);
            Gdx.app.log("ReflectionTest", "X: " + x);
            fx.set(vector2, 30f);
            if(vector2.x != 30f) throw new IllegalStateException("The reflected field was not updated");
            Gdx.app.log("ReflectionTest", "vector2 updated: " + vector2);


//            Vector2 fromDefaultConstructor = ClassReflection.newInstance(Vector2.class);
//            Method mSet = ClassReflection.getMethod(Vector2.class, "set", float.class, float.class);
//
//            //TODO BUG NOTE: There is a bug with teavm where the invoke args needs to have the same type as the method parameter.
//            //TODO Ex: calling 10 and 11 as a integer will fail because vector2.set params is float.
//
//            mSet.invoke(fromDefaultConstructor, 10f, 11f);
//            println("Set to 10/11: " + fromDefaultConstructor);
//            Constructor copyConstroctor = ClassReflection.getConstructor(Vector2.class, Vector2.class);
//            Vector2 fromCopyConstructor = (Vector2)copyConstroctor.newInstance(fromDefaultConstructor);
//            println("From copy constructor: " + fromCopyConstructor);
//
//            Method mMul = ClassReflection.getMethod(Vector2.class, "scl", float.class);
//            println("Multiplied by 2; " + mMul.invoke(fromCopyConstructor, 2f));
//
//            Method mNor = ClassReflection.getMethod(Vector2.class, "nor");
//            println("Normalized: " + mNor.invoke(fromCopyConstructor));
//
//            Vector2 fieldCopy = new Vector2();
//            Field fx = ClassReflection.getField(Vector2.class, "x");
//            Field fy = ClassReflection.getField(Vector2.class, "y");
//            fx.set(fieldCopy, fx.get(fromCopyConstructor));
//            fy.set(fieldCopy, fy.get(fromCopyConstructor));
//            println("Copied field by field: " + fieldCopy);
//
//            Json json = new Json();
//            String jsonString = json.toJson(fromCopyConstructor);
//            Vector2 fromJson = json.fromJson(Vector2.class, jsonString);
//            println("JSON serialized: " + jsonString);
//            println("JSON deserialized: " + fromJson);
//            fromJson.x += 1;
//            fromJson.y += 1;
//            println("JSON deserialized + 1/1: " + fromJson);
//
            Object numbers = ArrayReflection.newInstance(int.class, 5);
            ArrayReflection.set(numbers, 1, 42);
            Object strings = ArrayReflection.newInstance(String.class, 5);
            ArrayReflection.set(strings, 2, "test string");
            if(ArrayReflection.getLength(numbers) != 5 || !Integer.valueOf(42).equals(ArrayReflection.get(numbers, 1))
                    || ArrayReflection.getLength(strings) != 5 || !"test string".equals(ArrayReflection.get(strings, 2))) {
                throw new IllegalStateException("Reflective array writes and reads disagreed");
            }
            println("Vector2 field and array reflection passed.");
        } catch (Exception e) {
            failure = e;
            message += "FAILED: " + e.getMessage() + "\n";
            message += e.getClass();
        }
    }

    private void println (String line) {
        message += line + "\n";
    }

    @Override
    public void render () {
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.begin();
        font.draw(batch, message, 20, Gdx.graphics.getHeight() - 20);
        batch.end();
    }

    @Override
    public void dispose () {
        batch.dispose();
        font.dispose();
    }
}