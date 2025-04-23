package org.gammaraylab;

import org.apache.batik.dom.svg.SAXSVGDocumentFactory;
import org.apache.batik.swing.JSVGCanvas;
import org.apache.batik.util.XMLResourceDescriptor;
import org.w3c.dom.svg.SVGDocument;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HalftoneSettingsPanel extends JPanel {
    JSlider  minLengthSlider, minLineGapSlider, minBrightnessSlider, maxBrightnessSlider, thresholdSlider;
    JSpinner minLengthField, minLineGapField, minBrightnessField, maxBrightnessField, thresholdField;
    private final List<Runnable> changeListeners = new ArrayList<>();
    private final List<Runnable> updateListeners = new ArrayList<>();
    private final List<Runnable> saveListeners = new ArrayList<>();
    private final List<Runnable> closeListeners = new ArrayList<>();
    private JFrame svgFrame;
    private JSVGCanvas svgCanvas = new JSVGCanvas(null, true, false); // dynamic document = true



    public HalftoneSettingsPanel() {
        svgCanvas.setDocumentState(JSVGCanvas.ALWAYS_DYNAMIC); // allows interactivity
        setLayout(new GridLayout(5, 1, 5, 5));

        minLengthSlider = createSlider(1, 10, 1, "Min Line Length (mm)");
        minLengthField = createSpinner(0.5, 0.5, 10.0, 0.5);

        minLineGapSlider = createSlider(1, 5, 1, "Min Distance Between Lines (mm)");
        minLineGapField = createSpinner(1.0, 0.2, 3.0, 0.1);

        minBrightnessSlider = createSlider(0, 255, 0, "Min Brightness");
        minBrightnessField = createSpinner(0, 0, 255, 1);

        maxBrightnessSlider = createSlider(0, 255, 255, "Max Brightness");
        maxBrightnessField = createSpinner(255, 0, 255, 1);

        thresholdSlider = createSlider(0, 255, 255, "Threshold");
        thresholdField = createSpinner(200, 0, 255, 1);

        bindSliderToSpinner(minLengthSlider, minLengthField);
        bindSliderToSpinner(minLineGapSlider, minLineGapField);
        bindSliderToSpinner(minBrightnessSlider, minBrightnessField);
        bindSliderToSpinner(maxBrightnessSlider, maxBrightnessField);
        bindSliderToSpinner(thresholdSlider, thresholdField);

        add(labeledRow("Min Line Length:", minLengthSlider, minLengthField));
        add(labeledRow("Line Spacing:      ", minLineGapSlider, minLineGapField));
        add(labeledRow("Min Brightness: ", minBrightnessSlider, minBrightnessField));
        add(labeledRow("Max Brightness: ", maxBrightnessSlider, maxBrightnessField));
        add(labeledRow("Threshold Value:", thresholdSlider, thresholdField));

        JButton okButton = new JButton("Update");
        okButton.addActionListener(e -> notifyOkPressed());
        add(okButton);

        JButton saveButton = new JButton("Save SVG");
        saveButton.addActionListener(e -> notifySavePressed());
        add(saveButton);

        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> notifyClosePressed());
        add(closeButton);

    }

    private JPanel labeledRow(String labelText, JSlider slider, JSpinner spinner) {
        JPanel outer = new JPanel();
        outer.setLayout(new BoxLayout(outer, BoxLayout.Y_AXIS));

        JPanel topRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JLabel label = new JLabel(labelText);
        topRow.add(label);
        topRow.add(spinner);  // Spinner next to label

        outer.add(topRow);
        outer.add(slider);

        return outer;
    }

    private JSlider createSlider(int min, int max, int value, String tooltip) {
        JSlider slider = new JSlider(min, max, value);
        slider.setMajorTickSpacing((max - min) / 4);
        slider.setPaintTicks(true);
        slider.setPaintLabels(true);
        slider.setToolTipText(tooltip);
        return slider;
    }

    private JSpinner createSpinner(double value, double min, double max, double step) {
        SpinnerNumberModel model = new SpinnerNumberModel(value, min, max, step);
        JSpinner spinner = new JSpinner(model);
        spinner.setPreferredSize(new Dimension(50, spinner.getPreferredSize().height)); // Increased width
        return spinner;
    }

    private void bindSliderToSpinner(JSlider slider, JSpinner spinner) {
        slider.addChangeListener(e -> {
            double val = slider.getValue();
            spinner.setValue(val);
            notifySettingsChanged();
        });
        spinner.addChangeListener(e -> {
            double val = (double) spinner.getValue();
            slider.setValue((int) val);
            notifySettingsChanged();
        });
    }

    public void updateSVG(BufferedImage image) {
        String svg = generateHalftoneSVG(image);
        displaySVG(svg);
//        displayInteractiveSVG(svg);
    }
    public void displaySVG(String svgContent) {
        if (svgFrame == null) {
            svgCanvas = new JSVGCanvas(null, true, false); // enable dynamic
            svgCanvas.setDocumentState(JSVGCanvas.ALWAYS_DYNAMIC); // allow updates

            svgFrame = new JFrame("Halftone SVG Preview");
            svgFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            svgFrame.setSize(800, 600);
            svgFrame.setLocation(200, 200);
            JScrollPane scrollPane = new JScrollPane(svgCanvas);
            svgFrame.add(scrollPane);

            // Enable mouse wheel zooming
            svgCanvas.addMouseWheelListener(e -> {
                AffineTransform at = svgCanvas.getRenderingTransform();
                double scale = (e.getWheelRotation() < 0) ? 1.1 : 0.9;
                at.scale(scale, scale);
                svgCanvas.setRenderingTransform(at, true);
            });

            // Enable mouse dragging for panning
            final Point[] lastPoint = {null};
            svgCanvas.addMouseListener(new MouseAdapter() {
                public void mousePressed(MouseEvent e) {
                    lastPoint[0] = e.getPoint();
                }
            });
            svgCanvas.addMouseMotionListener(new MouseMotionAdapter() {
                public void mouseDragged(MouseEvent e) {
                    if (lastPoint[0] != null) {
                        Point newPoint = e.getPoint();
                        double dx = newPoint.getX() - lastPoint[0].getX();
                        double dy = newPoint.getY() - lastPoint[0].getY();
                        AffineTransform at = svgCanvas.getRenderingTransform();
                        at.translate(dx, dy);
                        svgCanvas.setRenderingTransform(at, true);
                        lastPoint[0] = newPoint;
                    }
                }
            });
        }

        try {
            Reader reader = new StringReader(svgContent);
            String parser = XMLResourceDescriptor.getXMLParserClassName();
            SAXSVGDocumentFactory factory = new SAXSVGDocumentFactory(parser);
            SVGDocument doc = factory.createSVGDocument(null, reader);
            svgCanvas.setSVGDocument(doc); // correct method!
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (!svgFrame.isVisible()) {
            svgFrame.setVisible(true);
        }
    }

    public void saveSVG(BufferedImage image,String path, String name){
        String content= generateHalftoneSVG(image);
        try{
            FileWriter fr= new FileWriter(path+"/"+name);
            fr.write(content);
            fr.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private String generateHalftoneSVG(BufferedImage grayscaleImage) {
        int width = grayscaleImage.getWidth();
        int height = grayscaleImage.getHeight();

        double minLength=getMinLength();
        double lineSpacing=getMinLineSpacing();
        int minBrightness= getMinBrightness();
        int maxBrightness=getMaxBrightness();
        int threshold=getThreshold();

        StringBuilder svgBuilder = new StringBuilder();
        svgBuilder.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n");
        svgBuilder.append("<svg xmlns=\"http://www.w3.org/2000/svg\" version=\"1.1\" ");
        svgBuilder.append("width=\"").append(width).append("px\" height=\"").append(height).append("px\" viewBox=\"0 0 ").append(width).append(" ").append(height).append("\">\n");
        svgBuilder.append("<rect width=\"100%\" height=\"100%\" fill=\"pink\" fill-opacity=\"0.2\"/>\n");
        svgBuilder.append("<g stroke=\"black\" stroke-width=\"0.6\">\n");
        for (int y = 0; y < height; y += (int) Math.max(1, lineSpacing)) {
            boolean inLine = false;
            double lineStart = 0;

            for (int x = 0; x < width; x++) {
                int brightness = new Color(grayscaleImage.getRGB(x, y)).getRed();
                boolean isDark = brightness <= threshold;

                if (isDark && !inLine) {
                    // Start a new line segment
                    inLine = true;
                    lineStart = x;
                } else if (!isDark && inLine) {
                    // End of a dark segment — draw line
                    inLine = false;
                    double lineLength = x - lineStart;
                    if (lineLength >= minLength) {
                        svgBuilder.append(String.format(Locale.US,
                                "<line x1=\"%.2f\" y1=\"%.2f\" x2=\"%.2f\" y2=\"%.2f\" />\n",
                                lineStart, (double) y, (double) x, (double) y
                        ));
                    }
                }
            }

            // In case the line continues till the end of the row
            if (inLine) {
                double lineLength = width - lineStart;
                if (lineLength >= minLength) {
                    svgBuilder.append(String.format(Locale.US,
                            "<line x1=\"%.2f\" y1=\"%.2f\" x2=\"%.2f\" y2=\"%.2f\" />\n",
                            lineStart, (double) y, (double) width, (double) y
                    ));
                }
            }
        }

        svgBuilder.append("</g>\n</svg>\n");
        return svgBuilder.toString();
    }

    /************************************/

    public double getMinLength() {
        return (double) minLengthField.getValue();
    }

    public double getMinLineSpacing() {
        return (double) minLineGapField.getValue();
    }

    public int getMinBrightness() {
        return ((Number) minBrightnessField.getValue()).intValue();
    }

    public int getMaxBrightness() {
        return ((Number) maxBrightnessField.getValue()).intValue();
    }

    public int getThreshold() {
        return ((Number) thresholdField.getValue()).intValue();
    }

    public void addUpdateListener(Runnable listener) {
        updateListeners.add(listener);
    }

    public void addSaveListener(Runnable listener) {
        saveListeners.add(listener);
    }

    public void addCloseListener(Runnable listener) {
        closeListeners.add(listener);
    }

    private void notifySettingsChanged() {
        for (Runnable listener : changeListeners) {
            listener.run();
        }
    }

    private void notifyOkPressed() {
        for (Runnable listener : updateListeners) {
            listener.run();
        }
    }

    private void notifySavePressed() {
        for (Runnable listener : saveListeners) {
            listener.run();
        }
    }
    private void notifyClosePressed() {
        for (Runnable listener : closeListeners) {
            listener.run();
        }
    }

}
