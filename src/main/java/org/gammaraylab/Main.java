package org.gammaraylab;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class Main {

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java -jar HalftoneGen.jar <source-image-path> [destination-folder(default:/home/anadi/Programs/pico/sketch/svg/]");
            return;
        }
        String srcImage = args[0];
        String destPath="/home/anadi/Programs/pico/sketch/svg/";

        if (args.length > 1) {
            destPath= args[1];
            System.out.println("dest folder: /home/anadi/Programs/pico/sketch/svg/");
        }


        try {
            BufferedImage image = loadImage(srcImage);
            // Extract name from image path (e.g., "photo with space.jpg" → "photo with space.svg")
            String baseName = new File(srcImage).getName();
            int dotIndex = baseName.lastIndexOf('.');
            String svgName = (dotIndex > 0) ? baseName.substring(0, dotIndex) : baseName;

            displayImage(image,"Greyscale Image");
            HalftoneSettingsPanel settingsPanel = new HalftoneSettingsPanel();
            settingsPanel.addUpdateListener(() -> {
                settingsPanel.updateSVG(image);
            });

            String finalDestPath = destPath;
            settingsPanel.addSaveListener(() -> {
                settingsPanel.saveSVG(image, finalDestPath,svgName);
            });

            settingsPanel.addCloseListener(() -> {
                for (Window window : Window.getWindows()) {
                    if (window.isDisplayable()) {
                        window.dispose();
                    }
                }
            });
            showSettingsWindow(settingsPanel);
        } catch (IOException e) {
            System.err.println("Error loading image: " + e.getMessage());
        }
    }
    public static void displayImage(BufferedImage image, String title) {
        JFrame frame = new JFrame(title);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        ImageViewerPanel panel = new ImageViewerPanel(image);
        frame.setContentPane(new JScrollPane(panel));
        frame.pack();
        frame.setLocation(100, 100);
        frame.setVisible(true);
    }


    /**
     * Loads an image from the given file path.
     *
     * @param path Path to the image file.
     * @return BufferedImage object.
     * @throws IOException if the file can't be read.
     */
    static BufferedImage loadImage(String path) throws IOException {
        File file = new File(path);
        if (!file.exists()) {
            throw new IOException("Image file not found: " + path);
        }
        return convertToGrayscale(file);
    }

    /**
     * Converts the image file to a grayscale BufferedImage.
     *
     * @param file The image file to convert.
     * @return Grayscale BufferedImage.
     * @throws IOException if the image cannot be read.
     */
    static BufferedImage convertToGrayscale(File file) throws IOException {
        BufferedImage colorImage = ImageIO.read(file);
        if (colorImage == null) {
            throw new IOException("Invalid image file: " + file.getAbsolutePath());
        }

        BufferedImage grayImage = new BufferedImage(
                colorImage.getWidth(),
                colorImage.getHeight(),
                BufferedImage.TYPE_BYTE_GRAY);

        grayImage.getGraphics().drawImage(colorImage, 0, 0, null);
        return grayImage;
    }

    static void showSettingsWindow(HalftoneSettingsPanel settingsPanel) {

        JFrame frame = new JFrame("Halftone Settings");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); // Only this window closes
        frame.setContentPane(settingsPanel);
        frame.pack();
        frame.setLocation(150, 150);
        frame.setVisible(true);

        // Optional: Keep a reference if you want to close it from inside
        settingsPanel.addCloseListener(() -> frame.dispose());
    }

}