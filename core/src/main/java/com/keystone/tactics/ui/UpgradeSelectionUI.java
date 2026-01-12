package com.keystone.tactics.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.keystone.tactics.upgrades.Upgrade;
import com.keystone.tactics.upgrades.UpgradeTier;

import java.util.List;

/**
 * UI for upgrade selection between waves.
 * Displays 3 upgrade options with visual cards and handles selection.
 * Follows the neon aesthetic with clear information display.
 */
public class UpgradeSelectionUI {
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final ShapeRenderer shapeRenderer;

    private final Color bgDark = new Color(0.05f, 0.05f, 0.05f, 0.95f);
    private final Color cardBg = new Color(0.15f, 0.15f, 0.18f, 0.98f);
    private final Color accentCyan = new Color(0f, 1f, 1f, 1f);
    private final Color accentYellow = new Color(1f, 1f, 0.3f, 1f);
    private final Color textWhite = new Color(1f, 1f, 1f, 1f);
    private final Color textShadow = new Color(0f, 0f, 0f, 0.8f);
    private final Color hoverHighlight = new Color(0f, 1f, 1f, 0.3f);

    private final Color tierCommon = new Color(0.7f, 0.7f, 0.7f, 1f);
    private final Color tierUncommon = new Color(0.3f, 0.9f, 0.3f, 1f);
    private final Color tierRare = new Color(0.3f, 0.6f, 1f, 1f);
    private final Color tierLegendary = new Color(1f, 0.5f, 0f, 1f);

    private int currentWave;
    private List<Upgrade> upgradeChoices;
    private int hoveredIndex = -1;

    public UpgradeSelectionUI(SpriteBatch batch, BitmapFont font) {
        this.batch = batch;
        this.font = font;
        this.shapeRenderer = new ShapeRenderer();
    }

    /**
     * Set the upgrades to display.
     */
    public void setUpgradeChoices(int wave, List<Upgrade> choices) {
        this.currentWave = wave;
        this.upgradeChoices = choices;
        this.hoveredIndex = -1;
    }

    /**
     * Update hover state based on mouse position.
     * Returns the index of the hovered upgrade card, or -1 if none.
     */
    public int updateHover(int mouseX, int mouseY) {
        if (upgradeChoices == null || upgradeChoices.isEmpty()) {
            hoveredIndex = -1;
            return -1;
        }

        int screenWidth = Gdx.graphics.getWidth();
        int screenHeight = Gdx.graphics.getHeight();

        int worldY = screenHeight - mouseY;

        int cardWidth = 320;
        int cardHeight = 200;
        int spacing = 30;
        int totalWidth = (cardWidth * upgradeChoices.size()) + (spacing * (upgradeChoices.size() - 1));
        int startX = (screenWidth - totalWidth) / 2;
        int cardY = screenHeight / 2 - cardHeight / 2;

        hoveredIndex = -1;
        for (int i = 0; i < upgradeChoices.size(); i++) {
            int cardX = startX + i * (cardWidth + spacing);

            if (mouseX >= cardX && mouseX <= cardX + cardWidth &&
                worldY >= cardY && worldY <= cardY + cardHeight) {
                hoveredIndex = i;
                return i;
            }
        }

        return -1;
    }

    /**
     * Render the upgrade selection screen.
     */
    public void render() {
        if (upgradeChoices == null || upgradeChoices.isEmpty()) {
            return;
        }

        int screenWidth = Gdx.graphics.getWidth();
        int screenHeight = Gdx.graphics.getHeight();

        shapeRenderer.getProjectionMatrix().setToOrtho2D(0, 0, screenWidth, screenHeight);
        shapeRenderer.updateMatrices();
        batch.getProjectionMatrix().setToOrtho2D(0, 0, screenWidth, screenHeight);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(bgDark);
        shapeRenderer.rect(0, 0, screenWidth, screenHeight);
        shapeRenderer.end();

        renderTitle(screenWidth, screenHeight);

        renderUpgradeCards(screenWidth, screenHeight);

        renderInstructions(screenWidth);
    }

    private void renderTitle(int screenWidth, int screenHeight) {
        batch.begin();

        String title = "WAVE " + currentWave + " CLEARED!";
        float titleWidth = title.length() * 15;
        font.getData().setScale(2.0f);

        font.setColor(textShadow);
        font.draw(batch, title, screenWidth / 2f - titleWidth / 2f + 2, screenHeight - 62);

        font.setColor(accentCyan);
        font.draw(batch, title, screenWidth / 2f - titleWidth / 2f, screenHeight - 60);

        String subtitle = "Choose Your Upgrade";
        float subtitleWidth = subtitle.length() * 10;
        font.getData().setScale(1.3f);

        font.setColor(textShadow);
        font.draw(batch, subtitle, screenWidth / 2f - subtitleWidth / 2f + 2, screenHeight - 102);

        font.setColor(accentYellow);
        font.draw(batch, subtitle, screenWidth / 2f - subtitleWidth / 2f, screenHeight - 100);

        font.getData().setScale(1.0f);
        batch.end();
    }

    private void renderUpgradeCards(int screenWidth, int screenHeight) {
        int cardWidth = 320;
        int cardHeight = 200;
        int spacing = 30;
        int totalWidth = (cardWidth * upgradeChoices.size()) + (spacing * (upgradeChoices.size() - 1));
        int startX = (screenWidth - totalWidth) / 2;
        int cardY = screenHeight / 2 - cardHeight / 2;

        for (int i = 0; i < upgradeChoices.size(); i++) {
            int cardX = startX + i * (cardWidth + spacing);
            renderUpgradeCard(upgradeChoices.get(i), cardX, cardY, cardWidth, cardHeight, i, i == hoveredIndex);
        }
    }

    private void renderUpgradeCard(Upgrade upgrade, int x, int y, int width, int height, int index, boolean hovered) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(cardBg);
        shapeRenderer.rect(x, y, width, height);

        if (hovered) {
            shapeRenderer.setColor(hoverHighlight);
            shapeRenderer.rect(x, y, width, height);
        }
        shapeRenderer.end();

        Color tierColor = getTierColor(upgrade.getTier());
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(tierColor);
        Gdx.gl.glLineWidth(hovered ? 4f : 2f);
        shapeRenderer.rect(x, y, width, height);
        Gdx.gl.glLineWidth(1f);
        shapeRenderer.end();

        int tierBarHeight = 6;
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(tierColor);
        shapeRenderer.rect(x, y + height - tierBarHeight, width, tierBarHeight);
        shapeRenderer.end();

        batch.begin();

        String hotkey = getHotkey(index);
        font.getData().setScale(1.4f);

        font.setColor(textShadow);
        font.draw(batch, "[" + hotkey + "]", x + 11, y + height - 16);

        font.setColor(accentCyan);
        font.draw(batch, "[" + hotkey + "]", x + 10, y + height - 15);
        font.getData().setScale(1.0f);

        font.getData().setScale(1.3f);

        font.setColor(textShadow);
        drawWrappedText(upgrade.getName(), x + 11, y + height - 46, width - 20, 1.3f);

        font.setColor(accentYellow);
        drawWrappedText(upgrade.getName(), x + 10, y + height - 45, width - 20, 1.3f);
        font.getData().setScale(1.0f);

        font.getData().setScale(0.9f);

        font.setColor(textShadow);
        font.draw(batch, upgrade.getTier().getDisplayName().toUpperCase(), x + 11, y + height - 81);

        font.setColor(tierColor);
        font.draw(batch, upgrade.getTier().getDisplayName().toUpperCase(), x + 10, y + height - 80);
        font.getData().setScale(1.0f);

        font.getData().setScale(1.0f);

        font.setColor(textShadow);
        drawWrappedText(upgrade.getDescription(), x + 11, y + height - 106, width - 20, 1.0f);

        font.setColor(textWhite);
        drawWrappedText(upgrade.getDescription(), x + 10, y + height - 105, width - 20, 1.0f);
        font.getData().setScale(1.0f);

        batch.end();
    }

    private void renderInstructions(int screenWidth) {
        batch.begin();

        String instructions = "Click or press Q / W / E to select an upgrade";
        float instrWidth = instructions.length() * 7;
        font.getData().setScale(1.1f);

        font.setColor(textShadow);
        font.draw(batch, instructions, screenWidth / 2f - instrWidth / 2f + 2, 78);

        font.setColor(textWhite);
        font.draw(batch, instructions, screenWidth / 2f - instrWidth / 2f, 80);

        font.getData().setScale(1.0f);
        batch.end();
    }

    /**
     * Draw text with word wrapping within a specified width.
     */
    private void drawWrappedText(String text, float x, float y, float maxWidth, float scale) {
        String[] words = text.split(" ");
        StringBuilder currentLine = new StringBuilder();
        float currentY = y;
        float lineHeight = 16 * scale;

        for (String word : words) {
            String testLine = currentLine.isEmpty() ? word : currentLine + " " + word;
            float testWidth = testLine.length() * 7 * scale;

            if (testWidth > maxWidth && !currentLine.isEmpty()) {
                font.draw(batch, currentLine.toString(), x, currentY);
                currentY -= lineHeight;
                currentLine = new StringBuilder(word);
            } else {
                currentLine = new StringBuilder(testLine);
            }
        }

        if (!currentLine.isEmpty()) {
            font.draw(batch, currentLine.toString(), x, currentY);
        }
    }

    private Color getTierColor(UpgradeTier tier) {
        return switch (tier) {
            case COMMON -> tierCommon;
            case UNCOMMON -> tierUncommon;
            case RARE -> tierRare;
            case LEGENDARY -> tierLegendary;
        };
    }

    private String getHotkey(int index) {
        return switch (index) {
            case 0 -> "Q";
            case 1 -> "W";
            case 2 -> "E";
            default -> "";
        };
    }

    public void dispose() {
        try {
            shapeRenderer.dispose();
        } catch (Exception _) {
            // Already disposed or failed - ignore
        }
    }
}

