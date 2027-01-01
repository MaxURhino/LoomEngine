package net.maxurhino.loom_engine.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import net.maxurhino.loom_engine.Main;
import net.maxurhino.loom_engine.backend.utils.Flags;
import net.maxurhino.loom_engine.backend.utils.InterpolatedCamera;
import net.maxurhino.loom_engine.game.elements.Character;

import java.util.ArrayList;
import java.util.List;

public class PlayState extends State {
    private final List<Character> characters = new ArrayList<>();

    private final InterpolatedCamera camGame;
    private final InterpolatedCamera camHUD;
    public PlayState(Main game) {
        super(game);

        Character bf = new Character("bf", true);
        bf.setPosition(Flags.GAME_WIDTH / 2f, Flags.GAME_HEIGHT / 2f);
        characters.add(bf);

        this.camGame = new InterpolatedCamera(Flags.GAME_WIDTH, Flags.GAME_HEIGHT);
        this.camHUD  = new InterpolatedCamera(Flags.GAME_WIDTH, Flags.GAME_HEIGHT);

        this.centerCam = false;

        this.cameras.addAll(this.camGame, this.camHUD);

        this.camGame.setZoomLevel(0.75f);
        this.camGame.targetZoom = this.camGame.getZoomLevel();
    }

    @Override
    public void update(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.close();
            return;
        }

        super.update(delta);

        for (Character c : characters) {
            c.update(delta);
        }
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        camGame.viewport.apply();
        batch.setProjectionMatrix(camGame.combined);

        batch.begin();

        for (Character c : characters) {
            c.draw(batch, camGame);
        }

        batch.end();

        camHUD.viewport.apply();
        batch.setProjectionMatrix(camHUD.combined);

        batch.begin();

        batch.end();
    }

    @Override
    public void dispose() {
        super.dispose();

        for (Character c : characters) {
            c.dispose();
        }
    }
}