import org.opencv.core.*;
import org.opencv.videoio.VideoCapture;
import org.opencv.imgproc.Imgproc;
import org.opencv.highgui.HighGui;
import java.util.*;

public class Main {
    static {
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
    }

    public static void main(String[] args) {
        VideoCapture camera = new VideoCapture(0);
        if (!camera.isOpened()) {
            System.out.println("❌ Camera not found!");
            return;
        }

        double distanceToObject = 30.0;   // cm
        double focalLength = 875.0;       // Adjusted focal length for better accuracy

        Mat frame = new Mat();

        System.out.println("📷 Keep object in front of the camera (30 cm away)");
        System.out.println("❌ Press ESC to quit");

        while (true) {
            if (!camera.read(frame) || frame.empty()) {
                System.out.println("❌ Failed to capture frame");
                break;
            }

            Mat blurred = new Mat();
            Imgproc.GaussianBlur(frame, blurred, new Size(7, 7), 1.5);
            Mat gray = new Mat();
            Imgproc.cvtColor(blurred, gray, Imgproc.COLOR_BGR2GRAY);
            Mat edges = new Mat();
            Imgproc.Canny(gray, edges, 50, 100);

            List<MatOfPoint> contours = new ArrayList<>();
            Imgproc.findContours(edges, contours, new Mat(), Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE);

            Rect largestBox = null;
            double maxArea = 0;

            for (MatOfPoint contour : contours) {
                Rect rect = Imgproc.boundingRect(contour);
                if (rect.area() > maxArea && rect.height > 40) {
                    largestBox = rect;
                    maxArea = rect.area();
                }
            }

            if (largestBox != null) {
                int pixelHeight = largestBox.height;
                double realHeight = (pixelHeight * distanceToObject) / focalLength;

                // Draw bounding box
                Imgproc.rectangle(frame, largestBox.tl(), largestBox.br(), new Scalar(0, 255, 0), 3);

                // Draw vertical center line
                Point lineStart = new Point(largestBox.x + largestBox.width / 2.0, largestBox.y);
                Point lineEnd = new Point(lineStart.x, largestBox.y + largestBox.height);
                Imgproc.line(frame, lineStart, lineEnd, new Scalar(0, 0, 255), 3);

                // Draw horizontal base line
                Imgproc.line(frame, new Point(largestBox.x, largestBox.y + largestBox.height),
                        new Point(largestBox.x + largestBox.width, largestBox.y + largestBox.height), new Scalar(255, 0, 0), 2);

                // Label height
                Point labelPos = new Point(lineStart.x + 15, (lineStart.y + lineEnd.y) / 2);
                Imgproc.putText(frame,
                        String.format("Height: %.2f cm", realHeight),
                        labelPos,
                        Imgproc.FONT_HERSHEY_DUPLEX, 0.7, new Scalar(255, 255, 255), 2);
            }

            HighGui.imshow("📏 Real-Time Object Height Measurement", frame);
            if (HighGui.waitKey(30) == 27) break; // ESC to exit
        }

        camera.release();
        HighGui.destroyAllWindows();  //javac -cp lib/opencv-4120.jar -d bin src/Main.java 
                                     //java "-Djava.library.path=native" "-cp" "bin;lib/opencv-4120.jar" Main
   }
}