import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.*;
import java.io.*;
import java.util.*;
import java.util.List;          
import javax.sound.sampled.*;
import javax.swing.Timer;

public class Main extends JFrame {


    private static final String assetsFolder = "assets/";
    private static final String background= "background.png";
    private static final String menuImage = "menu.png";
    private static final String slipperImage = "slipper.png";
    private static final String slipperHitImage = "slipper_hit.png";
    private static final String playButtonImage = "play.png";

    private static final String[] crocImages = {
        "croc1.png", 
        "croc2.png", 
        "croc3.png",
        "croc4.png", 
        "croc5.png", 
        "croc6.png"
    };

    private static final String[] penaltyImages = {
        "penalty1.png", 
        "penalty2.png", 
        "penalty3.png"
    };

    private static final String[] clicksound = { "whack1.wav" };

    private static final int clipsPerSound = 1;

 
    private static final int[] holeCenterXs    = { 405, 730, 1050, 370, 730, 1075, 345, 725, 1105 };
    private static final int[] holeLineYs      = { 515, 515, 515, 620, 620, 620, 745, 745, 745 };
    private static final int[] holeSpriteSizes = { 200, 200, 200, 220, 220, 220, 240, 240, 240 };



    private static final int windowWidth = 1450;
    private static final int windowHeight = 1085;
    private static final String menuCard = "menu";
    private static final String gameCard = "game";

    private static final int playButtonX= 543;
    private static final int playButtonY= 700;
    private static final int playButtonWidth = 362;

    private static final int slipperHitCall = 140;
    private static final int slipperHitDuration = 150;
    private static final boolean slipperSwingwhack = true;


    private static final int gameDurationInSeconds = 30;
    private static final int crocPopsIn = 800;
    private static final int riseActionDelay = 15;
    private static final int riseAnimation = 12;
    private static final int penaltyChancePercent= 25;
    private static final int pointsPerCroc = 1;
    private static final int pointsLostPerPenalty = 1;

   
    private int score;
    private int timeLeft;
    private int activeHoleIndex;
    private boolean activeCharacterIsPenalty;
    private boolean gameRunning;

  
    private final Image[] loadcrocImages;
    private final Image[] loadpenaltyImages;


    private final CardLayout cardLayout;
    private final JPanel screenPanel;
    private final JLabel scoreLabel;
    private final JLabel timeLabel;
    private final JButton playButton;
    private final HoleSprite[] holeSprites;

     private final List<List<Clip>> clickSoundPools;

    private SlipperPane slipperPane;
    private Timer slipperHitTimer;

   private final Timer characterTimer;
    private final Timer countdownTimer;
    private final Timer riseTimer;


    public Main() {
        super("Whack-a-Croc");

      
        loadcrocImages = loadImages(crocImages);
        loadpenaltyImages = loadImages(penaltyImages);

       
        cardLayout = new CardLayout();
        screenPanel = new JPanel(cardLayout);
        scoreLabel = new JLabel("Score: 0", SwingConstants.CENTER);
        timeLabel = new JLabel("Time: " + gameDurationInSeconds, SwingConstants.CENTER);
        playButton = new JButton();
        holeSprites = new HoleSprite[holeCenterXs.length];
        clickSoundPools = new ArrayList<>();

        
        score = 0;
        timeLeft = gameDurationInSeconds;
        activeHoleIndex  = -1;
        activeCharacterIsPenalty = false;
        gameRunning = false;

    
        slipperPane = null;
        slipperHitTimer = null;

        
        screenPanel.add(buildMenuPanel(), menuCard);
        screenPanel.add(buildGamePanel(), gameCard);
        add(screenPanel, BorderLayout.CENTER);
        cardLayout.show(screenPanel, menuCard);

     
        characterTimer = new Timer(crocPopsIn, (ActionEvent event) -> popRandomCharacter());
        countdownTimer = new Timer(1000, (ActionEvent event) -> updateCountdown());
        riseTimer      = new Timer(riseActionDelay, (ActionEvent event) -> animateRise());

     
        playButton.addActionListener(event -> startGame());
        playButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent mouseEvent) {
                playRandomClickSound();
            }
        });

      
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "exitGame");
        getRootPane().getActionMap().put("exitGame", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                dispose();
                System.exit(0);
            }
        });

        setDefaultCloseOperation(EXIT_ON_CLOSE);

   
        setUpClickSounds();
        setUpSlipperCursor();
        pack();
        setLocationRelativeTo(null);
        setResizable(false);
    }





    private JLayeredPane buildMenuPanel() {
        JLayeredPane menuPanel = new JLayeredPane();
        menuPanel.setPreferredSize(new Dimension(windowHeight,windowWidth));

        addBackground(menuPanel, menuImage);

      
        ImageIcon originalPlayIcon = loadImageIcon(playButtonImage);
        int playButtonHeight = playButtonWidth * originalPlayIcon.getIconHeight() / originalPlayIcon.getIconWidth();

        playButton.setIcon(scaleIcon(originalPlayIcon, playButtonWidth, playButtonHeight));
        playButton.setBorderPainted(false);
        playButton.setContentAreaFilled(false);
        playButton.setFocusPainted(false);
        playButton.setBounds(playButtonWidth, playButtonX, playButtonY, playButtonHeight);
        menuPanel.add(playButton, JLayeredPane.PALETTE_LAYER);



        return menuPanel;
    }

    private JLayeredPane buildGamePanel() {
        JLayeredPane gamePanel = new JLayeredPane();
        gamePanel.setPreferredSize(new Dimension(windowHeight,windowWidth));

        addBackground(gamePanel, background);

        for (int holeIndex = 0; holeIndex < holeSprites.length; holeIndex++) {
            int spriteSize = holeSpriteSizes[holeIndex];
            int spriteX    = holeCenterXs[holeIndex] - spriteSize / 2;
            int spriteY    = holeLineYs[holeIndex]   - spriteSize;

            HoleSprite holeSprite = new HoleSprite();
            holeSprite.setBounds(spriteX, spriteY, spriteSize, spriteSize);

            final int clickedHoleIndex = holeIndex;
            holeSprite.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent mouseEvent) {
                    playRandomClickSound();
                    handleHoleClick(clickedHoleIndex, mouseEvent.getY());


                }
            });

            holeSprites[holeIndex] = holeSprite;
            gamePanel.add(holeSprite, JLayeredPane.PALETTE_LAYER);
        }

        int labelWidth = 220;
        int labelHeight = 50;
        int labelMargin = 15;

        styleHudLabel(scoreLabel);
        styleHudLabel(timeLabel);
        scoreLabel.setBounds(labelMargin, labelMargin, labelWidth, labelHeight);
        timeLabel.setBounds(windowWidth - labelWidth - labelMargin, labelMargin, labelWidth, labelHeight);

        gamePanel.add(scoreLabel, JLayeredPane.MODAL_LAYER);
        gamePanel.add(timeLabel,  JLayeredPane.MODAL_LAYER);

        return gamePanel;
    }

    private void addBackground(JLayeredPane panel, String imageName) {
        JLabel backgroundLabel = new JLabel(scaleToWindow(loadImageIcon(imageName)));
        backgroundLabel.setBounds(0, 0, windowWidth, windowHeight);
        panel.add(backgroundLabel, JLayeredPane.DEFAULT_LAYER);
    }






    private void styleHudLabel(JLabel hudLabel) {
        hudLabel.setFont(new Font("Arial", Font.BOLD, 28));
        hudLabel.setForeground(Color.WHITE);
        hudLabel.setOpaque(true);
        hudLabel.setBackground(new Color(30, 30, 30));
    }





    private ImageIcon loadImageIcon(String fileName) {
        return new ImageIcon(assetsFolder + fileName);
    }

    private Image loadImage(String fileName) {
        return loadImageIcon(fileName).getImage();
    }

    private Image[] loadImages(String[] imageNames) {
        Image[] loadedImages = new Image[imageNames.length];
        for (int imageIndex = 0; imageIndex < imageNames.length; imageIndex++) {
            loadedImages[imageIndex] = loadImage(imageNames[imageIndex]);
        }
        return loadedImages;
    }


    private ImageIcon scaleToWindow(ImageIcon source) {
        return scaleIcon(source, windowHeight, windowWidth);
    }

    private ImageIcon scaleIcon(ImageIcon source, int targetWidth, int targetHeight) {
        return new ImageIcon(source.getImage()
                .getScaledInstance(targetWidth, targetHeight, Image.SCALE_SMOOTH));
    }








    private void startGame() {
        score = 0;
        timeLeft = gameDurationInSeconds;
        gameRunning = true;

        scoreLabel.setText("Score: " + score);
        timeLabel.setText("Time: "  + timeLeft);

        cardLayout.show(screenPanel, gameCard);

        hideActiveCharacter();
        popRandomCharacter();

        characterTimer.restart();
        countdownTimer.restart();
    }

    private void popRandomCharacter() {
        hideActiveCharacter();

        int nextHoleIndex;
        do {
            nextHoleIndex = (int) (Math.random() * holeSprites.length);
        } while (nextHoleIndex == activeHoleIndex);

        activeCharacterIsPenalty = (Math.random() * 100) < penaltyChancePercent;

        Image chosenImage = activeCharacterIsPenalty
                ? loadpenaltyImages[(int) (Math.random() * loadpenaltyImages.length)]
                : loadcrocImages[(int) (Math.random() * crocImages.length)];

        activeHoleIndex = nextHoleIndex;
        holeSprites[activeHoleIndex].showCharacter(chosenImage);
        riseTimer.restart();
    }

    private void hideActiveCharacter() {
        riseTimer.stop();
        if (activeHoleIndex != -1) {
            holeSprites[activeHoleIndex].hideCharacter();
            activeHoleIndex = -1;
        }
    }



    private void animateRise() {
        if (activeHoleIndex == -1) {
            riseTimer.stop();
            
            return;
        }

        boolean fullyRisen = holeSprites[activeHoleIndex].rise(riseAnimation);
        if (fullyRisen) {
            riseTimer.stop();
        }
    }

    private void handleHoleClick(int clickedHoleIndex, int clickY) {
        if (!gameRunning || clickedHoleIndex != activeHoleIndex) {
            return;
        }
        if (!holeSprites[clickedHoleIndex].isCharacterVisibleAt(clickY)) {
            return;
        }

        triggerSlipperHit();

        if (activeCharacterIsPenalty) {
            score = Math.max(0, score - pointsLostPerPenalty);
        } else {
            score += pointsPerCroc;
        }
        scoreLabel.setText("Score: " + score);

        hideActiveCharacter();
        popRandomCharacter();
        characterTimer.restart();
    }

    private void updateCountdown() {
        timeLeft--;
        timeLabel.setText("Time: " + timeLeft);

        if (timeLeft <= 0) {
            endGame();
        }
    }

    private void endGame() {
        gameRunning = false;
        characterTimer.stop();
        countdownTimer.stop();
        hideActiveCharacter();

        JOptionPane.showMessageDialog(this,
                "Time's up! Final score: " + score,
                "Game Over",
                JOptionPane.INFORMATION_MESSAGE);

        cardLayout.show(screenPanel, menuCard);
    }








    private void setUpClickSounds() {
        for (String clickSoundName : clicksound) {
            loadClickSoundPool(clickSoundName);
        }

        if (clickSoundPools.isEmpty()) {
            return;
        }

       
        Toolkit.getDefaultToolkit().addAWTEventListener(awtEvent -> {
            if (!(awtEvent instanceof MouseEvent)) {
                return;
            }
            MouseEvent mouseEvent = (MouseEvent) awtEvent;
            if (!isEventFromThisWindow(mouseEvent)) {
                return;
            }

            Component sourceComponent = mouseEvent.getComponent();
            boolean clickedOnBackground = !(sourceComponent instanceof HoleSprite)
                    && sourceComponent != playButton;

            if (clickedOnBackground && mouseEvent.getID() == MouseEvent.MOUSE_PRESSED) {
                playRandomClickSound();
            }
        }, AWTEvent.MOUSE_EVENT_MASK);
    }

    private void loadClickSoundPool(String clickSoundName) {
        File clickSoundFile = new File(assetsFolder + clickSoundName);

        try (AudioInputStream audioStream = AudioSystem.getAudioInputStream(clickSoundFile)) {
            AudioInputStream playableStream = convertToPlayableFormat(audioStream);
            AudioFormat      playableFormat = playableStream.getFormat();
            byte[]           soundData      = playableStream.readAllBytes();

            List<Clip> clipPool = new ArrayList<>();
            for (int copyIndex = 0; copyIndex < clipsPerSound; copyIndex++) {
                try {
                    Clip soundCopy = AudioSystem.getClip();
                    soundCopy.open(playableFormat, soundData, 0, soundData.length);
                    clipPool.add(soundCopy);
                } catch (LineUnavailableException exception) {
                    break;
                }
            }

            clickSoundPools.add(clipPool);
        } catch (UnsupportedAudioFileException | IOException | IllegalArgumentException exception) {

        }
    }

  
    private AudioInputStream convertToPlayableFormat(AudioInputStream originalStream) {
        AudioFormat originalFormat = originalStream.getFormat();
        AudioFormat playableFormat = new AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                originalFormat.getSampleRate(),
                16,
                originalFormat.getChannels(),
                originalFormat.getChannels() * 2,
                originalFormat.getSampleRate(),
                false);

        if (originalFormat.matches(playableFormat)) {
            return originalStream;
        }
        try {
            return AudioSystem.getAudioInputStream(playableFormat, originalStream);
        } catch (IllegalArgumentException exception) {
            return originalStream;
        }
    }

    private void playRandomClickSound() {
        if (clickSoundPools.isEmpty()) {
            return;
        }

        List<Clip> chosenPool = clickSoundPools.get(
                (int) (Math.random() * clickSoundPools.size()));

        for (Clip soundCopy : chosenPool) {
            if (!soundCopy.isRunning()) {
                soundCopy.setFramePosition(0);
                soundCopy.start();
                return;
            }
        }


        Clip firstCopy = chosenPool.get(0);
        firstCopy.stop();
        firstCopy.setFramePosition(0);
        firstCopy.start();
    }







    private void setUpSlipperCursor() {
        Image loadSlipperImage    = loadImage(slipperImage);
        Image loadSlipperHitImage = loadImage(slipperHitImage);

        slipperPane = new SlipperPane(loadSlipperImage,loadSlipperHitImage, slipperHitCall);
        setGlassPane(slipperPane);
        slipperPane.setVisible(true);

        Cursor invisibleCursor = Toolkit.getDefaultToolkit().createCustomCursor(
                new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB),
                new Point(0, 0),
                "invisibleCursor");
        setCursor(invisibleCursor);

        slipperHitTimer = new Timer(slipperHitDuration,
                (ActionEvent event) -> slipperPane.showNormalImage());
        slipperHitTimer.setRepeats(false);

        Toolkit.getDefaultToolkit().addAWTEventListener(awtEvent -> {
            if (!(awtEvent instanceof MouseEvent)) {
                return;
            }
            MouseEvent mouseEvent = (MouseEvent) awtEvent;
            if (!isEventFromThisWindow(mouseEvent)) {
                return;
            }

            Point pointOnGlassPane = SwingUtilities.convertPoint(
                    mouseEvent.getComponent(), mouseEvent.getPoint(), slipperPane);
            slipperPane.moveTo(pointOnGlassPane);

            if (mouseEvent.getID() == MouseEvent.MOUSE_PRESSED && slipperSwingwhack) {
                triggerSlipperHit();
            }
        }, AWTEvent.MOUSE_MOTION_EVENT_MASK | AWTEvent.MOUSE_EVENT_MASK);
    }

    private boolean isEventFromThisWindow(MouseEvent mouseEvent) {
        Component sourceComponent = mouseEvent.getComponent();
        return sourceComponent != null
                && (sourceComponent == this
                    || SwingUtilities.getWindowAncestor(sourceComponent) == this);
    }

    private void triggerSlipperHit() {
        if (slipperPane == null) {
            return;
        }
        slipperPane.showHitImage();
        slipperHitTimer.restart();
    }



    private static class SlipperPane extends JComponent {

        private final Image slipperImage;
        private final Image slipperHitImage;
        private final int   drawWidth;
        private boolean     isShowingHitImage;
        private Point       mousePoint;

        SlipperPane(Image slipperImage, Image slipperHitImage, int drawWidth) {
            this.slipperImage      = slipperImage;
            this.slipperHitImage   = slipperHitImage;
            this.drawWidth         = drawWidth;
            this.isShowingHitImage = false;
            this.mousePoint        = null;
        }

        void moveTo(Point newMousePoint) {
            repaint(getSlipperBounds());
            mousePoint = newMousePoint;
            repaint(getSlipperBounds());
        }

        void showHitImage() {
            isShowingHitImage = true;
            repaint(getSlipperBounds());
        }

        void showNormalImage() {
            isShowingHitImage = false;
            repaint(getSlipperBounds());
        }

        private int heightOf(Image image) {
            return drawWidth * image.getHeight(null) / image.getWidth(null);
        }

        private Rectangle getSlipperBounds() {
            if (mousePoint == null) {
                return new Rectangle(0, 0, 0, 0);
            }
            int tallestHeight = Math.max(heightOf(slipperImage), heightOf(slipperHitImage));
            return new Rectangle(
                    mousePoint.x - drawWidth / 2 - 2,
                    mousePoint.y - tallestHeight / 2 - 2,
                    drawWidth + 4,
                    tallestHeight + 4);
        }

        @Override
        public boolean contains(int clickX, int clickY) {
            return false;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            if (mousePoint == null) {
                return;
            }
            Graphics2D graphics2D = (Graphics2D) graphics;
            graphics2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            Image imageToDraw = isShowingHitImage ? slipperHitImage : slipperImage;
            int   drawHeight  = heightOf(imageToDraw);

            graphics2D.drawImage(
                    imageToDraw,
                    mousePoint.x - drawWidth / 2,
                    mousePoint.y - drawHeight / 2,
                    drawWidth,
                    drawHeight,
                    null);
        }
    }




    private static class HoleSprite extends JComponent {

        private Image characterImage;
        private int   riseOffset;

        HoleSprite() {
            characterImage = null;
            riseOffset     = 0;
        }

        void showCharacter(Image newCharacterImage) {
            characterImage = newCharacterImage;
            riseOffset     = 0;
            repaint();
        }

        void hideCharacter() {
            characterImage = null;
            riseOffset     = 0;
            repaint();
        }

        boolean rise(int totalSteps) {
            int stepSize = Math.max(1, getHeight() / totalSteps);
            riseOffset = Math.min(getHeight(), riseOffset + stepSize);
            repaint();
            return riseOffset >= getHeight();
        }

        boolean isCharacterVisibleAt(int clickY) {
            return characterImage != null && clickY >= getHeight() - riseOffset;
        }

        @Override
        public boolean contains(int clickX, int clickY) {
            return isCharacterVisibleAt(clickY) && super.contains(clickX, clickY);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            if (characterImage == null) {
                return;
            }
            Graphics2D graphics2D = (Graphics2D) graphics;
            graphics2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            graphics2D.drawImage(
                    characterImage,
                    0,
                    getHeight() - riseOffset,
                    getWidth(),
                    getHeight(),
                    null);
        }
    }


    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}