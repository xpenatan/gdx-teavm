package com.github.xpenatan.gdx.teavm.examples.shared;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import java.util.function.Consumer;

final class ExamplePicker {
    final Stage stage = new Stage(new ScreenViewport());
    private final BitmapFont font = new BitmapFont();
    private final Label status;

    ExamplePicker(ExampleCase[] cases, Consumer<ExampleCase> select) {
        Label.LabelStyle heading = new Label.LabelStyle(font, Color.SKY);
        TextButton.TextButtonStyle buttonStyle = new TextButton.TextButtonStyle(null, null, null, font);
        buttonStyle.fontColor = Color.WHITE;
        buttonStyle.overFontColor = Color.CYAN;
        Table rows = new Table();
        rows.top().left().pad(10);
        TextButton[] buttons = new TextButton[cases.length];
        String group = "";
        for(int i = 0; i < cases.length; i++) {
            ExampleCase entry = cases[i];
            String nextGroup = entry.id.substring(0, entry.id.indexOf('/'));
            if(!nextGroup.equals(group)) {
                rows.add(new Label(nextGroup, heading)).left().padTop(12).row();
                group = nextGroup;
            }
            TextButton button = new TextButton(entry.name, buttonStyle);
            button.getLabelCell().left().expandX();
            button.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    Gdx.app.postRunnable(() -> select.accept(entry));
                }
            });
            buttons[i] = button;
            rows.add(button).growX().left().minHeight(30).row();
        }
        Table root = new Table();
        root.setFillParent(true);
        root.pad(12);
        root.add(new Label("Examples", heading)).left().row();
        status = new Label("Choose a test, or use the arrow keys and Enter. Esc or tap the upper-left corner to return.", new Label.LabelStyle(font, Color.LIGHT_GRAY));
        status.setWrap(true);
        root.add(status).growX().left().row();
        ScrollPane scroll = new ScrollPane(rows);
        scroll.setScrollingDisabled(true, false);
        root.add(scroll).grow();
        stage.addActor(root);
        stage.setScrollFocus(scroll);
        stage.getRoot().addListener(new InputListener() {
            private int index = -1;

            @Override public boolean keyDown(InputEvent event, int key) {
                if(buttons.length == 0) return false;
                if(key == Input.Keys.ENTER) {
                    ExampleCase entry = cases[Math.max(0, index)];
                    Gdx.app.postRunnable(() -> select.accept(entry));
                    return true;
                }
                if(key != Input.Keys.UP && key != Input.Keys.DOWN) return false;
                if(index >= 0) buttons[index].setColor(Color.WHITE);
                index = key == Input.Keys.DOWN ? (index + 1) % buttons.length
                        : (index <= 0 ? buttons.length - 1 : index - 1);
                TextButton button = buttons[index];
                button.setColor(Color.CYAN);
                scroll.scrollTo(button.getX(), button.getY(), button.getWidth(), button.getHeight());
                return true;
            }
        });
    }

    void showFailure(String message) {
        status.setText(message);
    }

    void draw() {
        ScreenUtils.clear(0.08f, 0.10f, 0.13f, 1);
        stage.act(Gdx.graphics.getDeltaTime());
        stage.draw();
    }

    void dispose() {
        stage.dispose();
        font.dispose();
    }
}
