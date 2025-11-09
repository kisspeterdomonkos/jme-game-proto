package com.mygame;

import com.jme3.app.SimpleApplication;
import com.jme3.input.ChaseCamera;
import com.jme3.input.KeyInput;
import com.jme3.input.controls.AnalogListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.RenderManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;


public class Main extends SimpleApplication {

    private Geometry player;
    private Node playerNode;
    private ChaseCamera chaseCam;
    private boolean isSprinting = false;
    private float sprintTime = 0f;
    private final float baseSpeed = 6f;
    private final float sprintSpeed = 8f;       // normál sprint
    private final float boostedSprintSpeed = 11f; // gyorsabb sprint (3 mp után)
    private final float sprintBoostDelay = 3f;  // mikor kapcsol be a gyors sprint
    private boolean isJumping = false;
    private float verticalVelocity = 0f;
    private final float gravity = -25f;   // gravitáció erőssége
    private final float jumpStrength = 10f; // ugrás erőssége
    private final float groundHeight = 0f;  // talaj Y szintje (ha a föld 0 magasságban van)



    public static void main(String[] args) {
        Main app = new Main();
        app.start();
    }

    private void initKeys() {
        inputManager.addMapping("Left", new KeyTrigger(KeyInput.KEY_A));
        inputManager.addMapping("Right", new KeyTrigger(KeyInput.KEY_D));
        inputManager.addMapping("Forward", new KeyTrigger(KeyInput.KEY_W));
        inputManager.addMapping("Backward", new KeyTrigger(KeyInput.KEY_S));
        inputManager.addMapping("Sprint", new KeyTrigger(KeyInput.KEY_LSHIFT));
        inputManager.addMapping("Jump", new KeyTrigger(KeyInput.KEY_SPACE));
        inputManager.addListener(analogListener, "Left", "Right", "Forward", "Backward");
        inputManager.addListener(actionListener, "Sprint");
        inputManager.addListener(actionListener, "Sprint", "Jump");
    }

    private final AnalogListener analogListener = (name, value, tpf) -> {
        float speed = baseSpeed * tpf; // alap sebesség minden frame-ben

        if (isSprinting) {
            sprintTime += tpf;

            // Ha eltelt 3 mp sprintben → gyorsabb módra vált
            if (sprintTime >= sprintBoostDelay) {
                speed = boostedSprintSpeed * tpf;
            } else {
                speed = sprintSpeed * tpf;
            }
        }

        // irányok a KAMERA szerint (Y nélkül)
        Vector3f forward = cam.getDirection().clone().setY(0).normalizeLocal();
        Vector3f right   = cam.getLeft().negate().setY(0).normalizeLocal();

        Vector3f move = new Vector3f();

        switch (name) {
            case "Forward":  move.addLocal(forward.mult(speed)); break;
            case "Backward": move.addLocal(forward.negate().mult(speed * 0.6f)); break;
            case "Left":     move.addLocal(right.negate().mult(speed * 0.8f)); break;
            case "Right":    move.addLocal(right.mult(speed * 0.8f)); break;
        }

        if (!move.equals(Vector3f.ZERO)) {
            playerNode.move(move);
            playerNode.lookAt(playerNode.getLocalTranslation().add(move), Vector3f.UNIT_Y);
        }
    };


    private final com.jme3.input.controls.ActionListener actionListener = (name, isPressed, tpf) -> {
        if (name.equals("Sprint")) {
            isSprinting = isPressed;
            if (!isPressed) {
                sprintTime = 0f; // elengedéskor újraindul
            }
        }
        
        if (name.equals("Jump") && isPressed && !isJumping) {
            isJumping = true;
            verticalVelocity = jumpStrength; // kezdő "felütés"
        }
    };

    
    @Override
    public void simpleInitApp() {
       // --- Háttér ---
        viewPort.setBackgroundColor(ColorRGBA.Cyan);

        // --- Föld ---
        Box groundBox = new Box(50, 0.1f, 50);
        Geometry ground = new Geometry("Ground", groundBox);
        Material matGround = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        matGround.setColor("Color", ColorRGBA.Green);
        ground.setMaterial(matGround);
        ground.setLocalTranslation(0, -0.1f, 0);
        rootNode.attachChild(ground);

        // --- Karakter (piros doboz) ---
        Box playerBox = new Box(0.5f, 1f, 0.5f);
        Geometry playerGeom = new Geometry("Player", playerBox);
        Material matPlayer = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        matPlayer.setColor("Color", ColorRGBA.Red);
        playerGeom.setMaterial(matPlayer);

        playerNode = new Node("PlayerNode");
        playerNode.attachChild(playerGeom);
        playerNode.setLocalTranslation(0, 1, 0);
        rootNode.attachChild(playerNode);

        flyCam.setEnabled(false);

        chaseCam = new ChaseCamera(cam, playerNode, inputManager);
        chaseCam.setDefaultDistance(10f);
        chaseCam.setMaxDistance(15f);
        chaseCam.setMinDistance(5f);
        chaseCam.setRotationSpeed(3f);
        chaseCam.setInvertVerticalAxis(true);
        chaseCam.setDragToRotate(false);
        chaseCam.setHideCursorOnRotate(true);
        chaseCam.setSmoothMotion(false);
        chaseCam.setTrailingEnabled(false);
        chaseCam.setLookAtOffset(new Vector3f(0, 2, 0));
        chaseCam.setDefaultVerticalRotation((float)Math.toRadians(20));
        inputManager.setCursorVisible(false);

        // Kamera korlátok (lehessen alá is nézni, de ne teljesen)
        chaseCam.setMinVerticalRotation((float)Math.toRadians(-75)); // alsó határ (alulról nézés)
        chaseCam.setMaxVerticalRotation((float)Math.toRadians(60));  // felső határ (felülnézet)

        inputManager.setCursorVisible(false);

        initKeys();
    }

    @Override
    public void simpleUpdate(float tpf) {
        if (inputManager.isCursorVisible()) {
            inputManager.setCursorVisible(false);
        }
        
        if (isJumping) {
            // alkalmazzuk a gravitációt
            verticalVelocity += gravity * tpf;
            playerNode.move(0, verticalVelocity * tpf, 0);

            // ha visszaér a földre
            if (playerNode.getLocalTranslation().y <= groundHeight + 1f) { // +1f mert a doboz félig a talaj felett van
                playerNode.setLocalTranslation(
                    playerNode.getLocalTranslation().x,
                    groundHeight + 1f,
                    playerNode.getLocalTranslation().z
                );
                verticalVelocity = 0f;
                isJumping = false;
            }
        }
    }

    @Override
    public void simpleRender(RenderManager rm) {
        //TODO: add render code
    }
}

