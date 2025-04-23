package org.gammaraylab;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;

public class ImageViewerPanel extends JPanel {
    private final BufferedImage image;
    private double zoomFactor = 1.0;
    private int translateX = 0, translateY = 0;
    private Point dragStart;

    public ImageViewerPanel(BufferedImage image) {
        this.image = image;

        addMouseWheelListener(e -> {
            if (e.getPreciseWheelRotation() < 0) {
                zoomFactor *= 1.1;
            } else {
                zoomFactor /= 1.1;
            }
            repaint();
        });

        addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                dragStart = e.getPoint();
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseDragged(MouseEvent e) {
                if (dragStart != null) {
                    int dx = e.getX() - dragStart.x;
                    int dy = e.getY() - dragStart.y;
                    translateX += dx;
                    translateY += dy;
                    dragStart = e.getPoint();
                    repaint();
                }
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        g2.translate(translateX, translateY);
        g2.scale(zoomFactor, zoomFactor);
        g2.drawImage(image, 0, 0, this);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(image.getWidth(), image.getHeight());
    }
}
