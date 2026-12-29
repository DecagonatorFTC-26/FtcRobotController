package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes.DetectorResult;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import java.util.List;

@TeleOp(name = "Pollen and Nectar Detector", group = "Vision")
public class PollenNectarDetector extends LinearOpMode {

    @Override
    public void runOpMode() {
        Limelight3A limelight = hardwareMap.get(Limelight3A.class, "limelight");
        limelight.setPollRateHz(50); // Check for new frames 50 times per second
       limelight.pipelineSwitch(1);
        limelight.start();           // Start reading data from the Limelight

        telemetry.addData("Status", "Ready. Press Play.");
        telemetry.update();

        waitForStart();

        while (opModeIsActive()) {
            // 2. Grab the newest vision result
            LLResult result = limelight.getLatestResult();

            if (result != null && result.isValid()) {
                List<DetectorResult> detections = result.getDetectorResults();

                if (detections.isEmpty()) {
                    telemetry.addData("Detected", "Nothing");
                } else {
                    for (int i = 0; i < detections.size(); i++) {
                        DetectorResult item = detections.get(i);
                        String label = item.getClassName().toLowerCase();
                        double x = item.getTargetXDegrees();
                        double y = item.getTargetYDegrees();

                        // 3. Identify if it is pollen or nectar
                        String kind;
                        if (label.contains("pollen")) {
                            kind = "POLLEN";
                        } else if (label.contains("nectar")) {
                            kind = "NECTAR";
                        } else {
                            kind = item.getClassName();
                        }

                        telemetry.addData(
                                "Object " + (i + 1),
                                "%s | X: %.1f deg, Y: %.1f deg",
                                kind,
                                x,
                                y
                        );
                    }
                }
            } else {
                telemetry.addData("Limelight", "Waiting for valid data...");
            }

            // 4. Send the text to the Driver Hub
            telemetry.update();

        }

        limelight.stop();
    }
}
