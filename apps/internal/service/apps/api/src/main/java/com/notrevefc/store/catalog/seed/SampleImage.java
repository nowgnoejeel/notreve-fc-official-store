package com.notrevefc.store.catalog.seed;

import java.awt.BasicStroke;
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

    JACKET {
        @Override
        void drawItem(Graphics2D graphics, Color color, Color trim) {
            drawLongSleeves(graphics, color, trim);
            graphics.setColor(trim);
            graphics.fillRoundRect(310, 115, 180, 60, 20, 20);
            graphics.fillRect(394, 175, 12, 505);
        }
    },

    HOODIE {
        @Override
        void drawItem(Graphics2D graphics, Color color, Color trim) {
            graphics.setColor(color);
            graphics.fillOval(290, 80, 220, 190);
            graphics.setColor(trim);
            graphics.fillOval(330, 120, 140, 120);
            drawLongSleeves(graphics, color, trim);
            graphics.setColor(trim);
            graphics.fillRect(360, 200, 8, 110);
            graphics.fillRect(432, 200, 8, 110);
            graphics.setStroke(new BasicStroke(8));
            graphics.drawPolygon(new Polygon(
                    new int[] {330, 470, 510, 510, 290, 290}, new int[] {480, 480, 540, 620, 620, 540}, 6));
        }
    },

    BEANIE {
        @Override
        void drawItem(Graphics2D graphics, Color color, Color trim) {
            graphics.setColor(color);
            graphics.fillArc(200, 220, 400, 560, 0, 180);
            graphics.setColor(trim);
            graphics.fillOval(345, 130, 110, 110);
            graphics.fillRoundRect(180, 470, 440, 110, 30, 30);
        }
    },

    BACKPACK {
        @Override
        void drawItem(Graphics2D graphics, Color color, Color trim) {
            graphics.setColor(trim);
            graphics.setStroke(new BasicStroke(22));
            graphics.drawArc(340, 110, 120, 130, 0, 180);
            graphics.setColor(color);
            graphics.fillRoundRect(220, 160, 360, 520, 160, 160);
            graphics.setColor(trim);
            graphics.setStroke(new BasicStroke(10));
            graphics.drawRoundRect(270, 430, 260, 190, 40, 40);
            graphics.drawLine(270, 490, 530, 490);
        }
    },

    BALL {
        @Override
        void drawItem(Graphics2D graphics, Color color, Color trim) {
            graphics.setColor(color);
            graphics.fillOval(180, 180, 440, 440);
            graphics.setColor(trim);
            graphics.setStroke(new BasicStroke(10));
            graphics.drawOval(180, 180, 440, 440);
            for (int i = 0; i < 5; i++) {
                double angle = Math.toRadians(72 * i - 90);
                graphics.drawLine(400, 400, (int) (400 + 220 * Math.cos(angle)), (int) (400 + 220 * Math.sin(angle)));
            }
            graphics.fill(pentagon(400, 400, 85));
        }

        private Polygon pentagon(int x, int y, int radius) {
            Polygon pentagon = new Polygon();
            for (int i = 0; i < 5; i++) {
                double angle = Math.toRadians(72 * i - 90);
                pentagon.addPoint((int) (x + radius * Math.cos(angle)), (int) (y + radius * Math.sin(angle)));
            }
            return pentagon;
        }
    },

    KEYRING {
        @Override
        void drawItem(Graphics2D graphics, Color color, Color trim) {
            graphics.setColor(trim);
            graphics.setStroke(new BasicStroke(18));
            graphics.drawOval(310, 110, 180, 180);
            graphics.fillRect(388, 285, 24, 90);
            graphics.setColor(color);
            graphics.fillRoundRect(270, 370, 260, 300, 60, 60);
            graphics.setColor(trim);
            graphics.fillRect(270, 490, 260, 60);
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

    private static void drawLongSleeves(Graphics2D graphics, Color color, Color trim) {
        graphics.setColor(color);
        graphics.fill(new Polygon(
                new int[] {300, 500, 620, 700, 610, 560, 560, 240, 240, 190, 100, 180},
                new int[] {160, 160, 220, 620, 640, 400, 680, 680, 400, 640, 620, 220}, 12));
        graphics.setColor(trim);
        graphics.fillRect(240, 655, 320, 25);
    }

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
