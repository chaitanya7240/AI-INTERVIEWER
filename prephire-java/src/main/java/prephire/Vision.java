package prephire;

import java.io.*;
import java.nio.file.*;
import java.util.Base64;
import org.opencv.core.*;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.objdetect.CascadeClassifier;

final class Vision {
    private final CascadeClassifier faces,eyes;
    Vision() throws IOException {
        nu.pattern.OpenCV.loadLocally();
        faces=load("haarcascade_frontalface_default.xml");
        eyes=load("haarcascade_eye.xml");
    }
    private CascadeClassifier load(String name) throws IOException {
        Path file=Files.createTempFile("prephire-",".xml");
        file.toFile().deleteOnExit();
        try(var input=Vision.class.getResourceAsStream("/vision/"+name)) {
            Files.copy(input,file,StandardCopyOption.REPLACE_EXISTING);
        }
        var classifier=new CascadeClassifier(file.toString());
        if(classifier.empty()) throw new IOException("Could not initialize camera detector");
        return classifier;
    }
    synchronized String evaluate(String uri) {
        String prefix="data:image/jpeg;base64,";
        if(!uri.startsWith(prefix)||uri.length()>200000) throw new IllegalArgumentException();
        byte[] bytes=Base64.getDecoder().decode(uri.substring(prefix.length()));
        if(bytes.length==0) throw new IllegalArgumentException();
        MatOfByte encoded=new MatOfByte(bytes);
        Mat frame=new Mat();
        MatOfRect boxes=new MatOfRect();
        try {
            frame.release();
            frame=Imgcodecs.imdecode(encoded,Imgcodecs.IMREAD_GRAYSCALE);
            if(frame.empty()) throw new IllegalArgumentException();
            faces.detectMultiScale(frame,boxes,1.3,5);
            if (boxes.empty()) return "no_face";
            for(Rect face:boxes.toArray()) {
                Mat crop=frame.submat(face);
                MatOfRect detected=new MatOfRect();
                try {
                    eyes.detectMultiScale(crop,detected);
                    if(detected.total()>=2) return "focused";
                } finally { crop.release(); detected.release(); }
            }
            return "looking_away";
        } finally { encoded.release(); frame.release(); boxes.release(); }
    }
}
