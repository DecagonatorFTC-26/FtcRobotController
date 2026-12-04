package practice;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import org.firstinspires.ftc.teamcode.mechanisms.HardwareConfig;

@Autonomous(name = "AutonomousShooting")
public class AutonomousShooting extends LinearOpMode {

    HardwareConfig config = new HardwareConfig();

    @Override
    public void runOpMode() throws InterruptedException {
        config.init(hardwareMap);

        waitForStart();

        if (opModeIsActive()) {

            telemetry.addData("Status", "Initialized");

            //Drive backward off the wall and spinning the flywheel

            config.frontLeftMotor.setPower(0.5);
            config.frontRightMotor.setPower(0.5);
            config.backLeftMotor.setPower(0.5);
            config.backRightMotor.setPower(0.5);
            sleep(700);

            stopDriveMotors();
            config.feederServo.setPosition(0.8);
            config.flywheelMotor.setPower(0.40);
            sleep(3000);
            config.intakeMotor.setPower(0.90);
            sleep(4000);

            config.stopAllMotors();
            sleep(300);
            //sleep(2000);
            //Strafe to the right
            config.frontLeftMotor.setPower(-0.5);
            config.frontRightMotor.setPower(0.5);
            config.backLeftMotor.setPower(0.5);
            config.backRightMotor.setPower(-0.5);
            sleep(1300);

            stopDriveMotors();
            sleep(500);

            //Drive backward the parking zone
            config.frontLeftMotor.setPower(0.5);
            config.frontRightMotor.setPower(0.5);
            config.backLeftMotor.setPower(0.5);
            config.backRightMotor.setPower(0.5);
            sleep(4000);

            //Stop all the motors
            config.stopAllMotors();
            telemetry.addData("Status", "Complete - Parked");
            telemetry.update();
        }
    }
    
    private void stopDriveMotors() {
        config.frontLeftMotor.setPower(0);
        config.frontRightMotor.setPower(0);
        config.backLeftMotor.setPower(0);
        config.backRightMotor.setPower(0);
    }
}