import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;

public class GamePanel extends JPanel implements ActionListener {

    private Timer timer;
    private Player player;
    private int score = 0;

    private ArrayList<Bullet> bullets;
    private ArrayList<Monster> monsters;

    private long lastMonsterSpawn = 0;
    private boolean gameOver = false;

    private BufferedImage background;

    // Écran du jeu
    public GamePanel() {
        setPreferredSize(new Dimension(700, 700));
        setBackground(Color.BLACK);

        player = new Player(350, 350, 700, 700);

        bullets = new ArrayList<>();
        monsters = new ArrayList<>();

        timer = new Timer(16, this);
        timer.start();

        // Fond du jeu
        loadBackground();

        addMouseListener(new MouseHandler(player, bullets));
        addKeyListener(new KeyboardHandler(player));
        setFocusable(true);
    }

    // Chargement du fond
    private void loadBackground() {
        try {
            background = ImageIO.read(getClass().getResource("/resources/background.jpg"));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Boucle du jeu (appelée ~60 fois/sec)
    @Override
    public void actionPerformed(ActionEvent e) {
        if (!gameOver) {
            updateGame();
        }
        repaint();
    }

    // Mise à jour globale du jeu
    private void updateGame() {
        player.update();
        updateBullets();
        spawnMonsters();
        updateMonsters();
        handleCollisions();
        checkGameOver();
    }

    // Mise à jour des balles
    private void updateBullets() {
        for (Bullet b : bullets) {
            b.update();
        }
        bullets.removeIf(b -> b.isOffScreen(getWidth(), getHeight()));
    }

    // Apparition des monstres
    private void spawnMonsters() {
        long currentTime = System.currentTimeMillis();

        if (currentTime - lastMonsterSpawn >= getSpawnInterval()) {
            monsters.add(createMonster());
            lastMonsterSpawn = currentTime;
        }
    }

    // Création d’un monstre
    private Monster createMonster() {
        int width = getWidth() > 0 ? getWidth() : 700;
        int height = getHeight() > 0 ? getHeight() : 700;

        int side = (int) (Math.random() * 4);
        int x = 0, y = 0;

        switch (side) {
            case 0: // Haut
                x = (int) (Math.random() * width);
                y = 0;
                break;
            case 1: // Bas
                x = (int) (Math.random() * width);
                y = height;
                break;
            case 2: // Gauche
                x = 0;
                y = (int) (Math.random() * height);
                break;
            case 3: // Droite
                x = width;
                y = (int) (Math.random() * height);
                break;
        }

        // Ajout des monstres plus forts au fur et à mesure
        ArrayList<MonsterType> availableTypes = new ArrayList<>();
        availableTypes.addAll(Arrays.asList(MonsterType.BASIC, MonsterType.HIT, MonsterType.FAST));

        if (score >= 100) {
            availableTypes.addAll(Arrays.asList(MonsterType.STRANGE, MonsterType.TANK, MonsterType.LOVE));
        }
        if (score >= 250) {
            availableTypes.add(MonsterType.PERFECT);
        }
        if (score >= 450) {
            availableTypes.add(MonsterType.BOSS);
        }

        MonsterType randomType = availableTypes.get((int) (Math.random() * availableTypes.size()));

        double speedMultiplier = 1.0 + (score / 1000.0); // +1% vitesse tous les 100 points

        return new Monster(x, y, randomType, speedMultiplier, player);
    }

    // Mise à jour des monstres
    private void updateMonsters() {
        for (Monster m : monsters) {
            m.update();
        }
    }

    // Gestion des collisions
    private void handleCollisions() {
        ArrayList<Bullet> bulletsToRemove = new ArrayList<>();
        ArrayList<Monster> monstersToRemove = new ArrayList<>();

        // Collision balles / monstres
        for (Monster m : monsters) {
            for (Bullet b : bullets) {
                double dx = m.getX() - b.getX();
                double dy = m.getY() - b.getY();

                if (dx * dx + dy * dy < 400) { // distance² < 20²
                    m.takeDamage(1);
                    bulletsToRemove.add(b);

                    if (m.isDead()) {
                        score += m.getPoints();
                        monstersToRemove.add(m);
                    }
                }
            }
        }

        bullets.removeAll(bulletsToRemove);
        monsters.removeAll(monstersToRemove);

        handlePlayerCollision();
    }

    // Collision joueur / monstre
    private void handlePlayerCollision() {
        Monster monsterToRemove = null;

        for (Monster m : monsters) {
            double dx = (m.getX() + 20) - (player.getX() + player.getSize() / 2);
            double dy = (m.getY() + 20) - (player.getY() + player.getSize() / 2);

            if (dx * dx + dy * dy < 900) {
                player.takeDamage(m.getDamage());
                monsterToRemove = m;
                break;
            }
        }

        if (monsterToRemove != null) {
            monsters.remove(monsterToRemove);
        }
    }

    // Vérifie si le joueur est mort
    private void checkGameOver() {
        if (player.getHealth() <= 0) {
            gameOver = true;
            timer.stop();
        }
    }

    // Affichage
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        drawBackground(g);
        drawEntities(g);
        drawUI(g);

        if (gameOver) {
            drawGameOver(g);
        }
    }

    private void drawBackground(Graphics g) {
        if (background != null) {
            g.drawImage(background, 0, 0, getWidth(), getHeight(), null);
        }
    }

    private void drawEntities(Graphics g) {
        player.draw(g);

        for (Bullet b : bullets) b.draw(g);
        for (Monster m : monsters) m.draw(g);
    }

    private void drawUI(Graphics g) {
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 20));
        g.drawString("Score: " + score, 15, 30);

        // Barre de vie
        g.setColor(Color.RED);
        g.fillRect(10, 10, 200, 20);

        g.setColor(Color.GREEN);
        int lifeWidth = (int) (200 * ((double) player.getHealth() / player.getMaxHealth()));
        g.fillRect(10, 10, lifeWidth, 20);

        g.setColor(Color.WHITE);
        g.drawRect(10, 10, 200, 20);
    }

    private void drawGameOver(Graphics g) {
        g.setFont(new Font("Arial", Font.BOLD, 40));
        g.setColor(Color.WHITE);
        g.drawString("GAME OVER", getWidth() / 2 - 140, getHeight() / 2);
    }

    // Intervalle de spawn (diminue avec le score)
    private long getSpawnInterval() {
        return Math.max(200, 1800 - score);
    }
}
