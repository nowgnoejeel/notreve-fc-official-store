package com.notrevefc.store.catalog.seed;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

import javax.imageio.ImageIO;

/** 실제 상품 사진 대신 쓸 예시 이미지를 그린다. */
enum SampleImage {

    SHIRT {
        @Override
        void drawItem(Graphics2D graphics, Color color, Color trim) {
            graphics.setColor(color);
            graphics.fill(new Polygon(
                    new int[] {290, 510, 690, 620, 560, 560, 240, 240, 180, 110},
                    new int[] {150, 150, 260, 390, 350, 680, 680, 350, 390, 260}, 10));
            graphics.setColor(trim);
            graphics.fill(new Polygon(new int[] {290, 510, 400}, new int[] {150, 150, 240}, 3));
            graphics.fillRect(240, 655, 320, 25);
        }
    },

    SHORTS {
        @Override
        void drawItem(Graphics2D graphics, Color color, Color trim) {
            graphics.setColor(color);
            graphics.fill(new Polygon(
                    new int[] {220, 580, 650, 430, 400, 370, 150},
                    new int[] {200, 200, 600, 620, 400, 620, 600}, 7));
            graphics.setColor(trim);
            graphics.fillRect(220, 200, 360, 35);
        }
    },

    SOCKS {
        @Override
        void drawItem(Graphics2D graphics, Color color, Color trim) {
            for (int x : new int[] {200, 430}) {
                graphics.setColor(color);
                graphics.fillRect(x, 140, 110, 420);
                graphics.fillRoundRect(x, 500, 210, 120, 100, 100);
                graphics.setColor(trim);
                graphics.fillRect(x, 140, 110, 60);
            }
        }
    },

    SCARF {
        @Override
        void drawItem(Graphics2D graphics, Color color, Color trim) {
            graphics.setColor(color);
            graphics.fillRect(120, 330, 560, 140);
            graphics.setColor(trim);
            for (int x = 160; x < 680; x += 120) {
                graphics.fillRect(x, 330, 40, 140);
            }
        }
    },

    MUG {
        @Override
        void drawItem(Graphics2D graphics, Color color, Color trim) {
            graphics.setColor(trim);
            graphics.fillOval(480, 300, 180, 200);
            graphics.setColor(BACKGROUND);
            graphics.fillOval(520, 340, 100, 120);
            graphics.setColor(color);
            graphics.fillRoundRect(230, 220, 320, 360, 40, 40);
        }
    };

    private static final int SIZE = 800;
    private static final Color BACKGROUND = new Color(0xEEF0F3);

    abstract void drawItem(Graphics2D graphics, Color color, Color trim);

    byte[] draw(Color color, Color trim) {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(BACKGROUND);
        graphics.fillRect(0, 0, SIZE, SIZE);
        drawItem(graphics, color, trim);
        graphics.dispose();

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "png", output);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return output.toByteArray();
    }
}
