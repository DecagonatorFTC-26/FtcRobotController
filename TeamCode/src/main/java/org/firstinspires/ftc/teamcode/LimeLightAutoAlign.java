package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

@TeleOp(name = "TeleOp auto align", group = "TeleOp")
public class LimeLightAutoAlign extends LinearOpMode {

    static final double[][] BLUE_SPOTS = {
            {38, 0.0, 0.0, 0},
            {39, 0.0, 0.0, 0},
            {40, 0.0, 0.0, 0},
            {41, 0.0, 0.0, 0},

            {42, 0.0, 0.0, 180},
            {43, 0.0, 0.0, 180},
            {44, 0.0, 0.0, 180},
            {45, 0.0, 0.0, 180},
    };

    static final double KP_TURN   = 0.015;
    static final double KP_STRAFE = 0.025;
    static final double KP_DRIVE  = 0.030;

    static final double STICK_DEADZONE = 0.1;
    static final double MIN_POWER = 0.08;
    static final double MAX_POWER = 0.35;
    static final double DRIVE_SPEED = 1.0;

    static final double TURN_TOL = 2.0, TX_TOL = 1.5, TY_TOL = 1.0;

    static final double MAX_TY_ERROR = 15.0;

    private DcMotor frontLeft, frontRight, backLeft, backRight;
    private Limelight3A limelight;
    private IMU imu;
    private boolean wasAligned = false;

    static final double TRIGGER_THRESHOLD = 0.5;

    private boolean alignButton() {
        return gamepad1.left_trigger > TRIGGER_THRESHOLD;
    }

    private double stickForward() { return deadzone(-gamepad1.right_stick_y); }
    private double stickStrafe()  { return deadzone(-gamepad1.left_stick_y); }
    private double stickTurn()    { return deadzone(gamepad1.left_stick_x); }

    private double deadzone(double v) {
        return Math.abs(v) > STICK_DEADZONE ? v * DRIVE_SPEED : 0;
    }

    @Override
    public void runOpMode() {
        setupHardware();
        waitForStart();

        while (opModeIsActive()) {
            if (gamepad1.back) imu.resetYaw();

            double heading = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
            LLResult result = limelight.getLatestResult();

            if (alignButton()) {
                autoAlign(result, heading);
            } else {
                wasAligned = false;
                drive(stickForward(), stickStrafe(), stickTurn()); // normal driving
            }

            showTuningInfo(result, heading);
        }
        limelight.stop();
    }

    private void autoAlign(LLResult result, double heading) {
        double[][] spots = BLUE_SPOTS;

        double[] spot = null;
        LLResultTypes.FiducialResult tag = null;
        if (isFresh(result)) {
            for (LLResultTypes.FiducialResult seen : result.getFiducialResults()) {
                for (double[] s : spots) {
                    boolean recorded = s[1] != 0 || s[2] != 0;
                    if (recorded && seen.getFiducialId() == (int) s[0]) {
                        spot = s;
                        tag = seen;
                    }}
            }}

        boolean useTag = spot != null
                && Math.abs(spot[2] - tag.getTargetYDegrees()) <= MAX_TY_ERROR;

        if (!useTag) {
            double wall = Math.abs(AngleUnit.normalizeDegrees(heading)) <= 90 ? 0 : 180;
            double error = AngleUnit.normalizeDegrees(wall - heading);
            double turnAssist = -power(error, KP_TURN, TURN_TOL);
            if (stickTurn() != 0) turnAssist = stickTurn();
            drive(stickForward(), stickStrafe(), turnAssist);
            wasAligned = false;
            telemetry.addLine("ALIGN: no tag, squaring only. You drive.");
            return;
        }

        double txError = tag.getTargetXDegrees() - spot[1];
        double tyError = spot[2] - tag.getTargetYDegrees();
        double turnError = AngleUnit.normalizeDegrees(spot[3] - heading);

        double turn    = -power(turnError, KP_TURN, TURN_TOL);
        double strafe  = power(txError, KP_STRAFE, TX_TOL);
        double forward = power(tyError, KP_DRIVE, TY_TOL);

        if (Math.abs(turnError) > 10) {
            strafe = 0;
            forward = 0;
        }

        drive(stickForward() != 0 ? stickForward() : forward,
                stickStrafe()  != 0 ? stickStrafe()  : strafe,
                stickTurn()    != 0 ? stickTurn()    : turn);

        boolean aligned = turn == 0 && strafe == 0 && forward == 0;
        if (aligned && !wasAligned) gamepad1.rumble(300);
        wasAligned = aligned;
        telemetry.addLine(aligned ? "ALIGN: DONE" : "ALIGN: moving");
    }

    private double power(double error, double kP, double tolerance) {
        if (Math.abs(error) <= tolerance) return 0;
        double p = Range.clip(Math.abs(error) * kP, MIN_POWER, MAX_POWER);
        return Math.copySign(p, error);
    }

    private boolean isFresh(LLResult r) {
        return r != null && r.isValid() && r.getStaleness() < 100;
    }

    private void drive(double forward, double strafe, double turn) {
        double max = Math.max(1.0, Math.abs(forward) + Math.abs(strafe) + Math.abs(turn));
        frontLeft.setPower((forward + strafe + turn) / max);
        backLeft.setPower((forward - strafe + turn) / max);
        frontRight.setPower((forward - strafe - turn) / max);
        backRight.setPower((forward + strafe - turn) / max);
    }
    private void showTuningInfo(LLResult result, double heading) {
        telemetry.addData("Heading", "%.1f", heading);
        if (isFresh(result)) {
            for (LLResultTypes.FiducialResult t : result.getFiducialResults()) {
                telemetry.addData("Tag " + t.getFiducialId(), "tx %.1f   ty %.1f",
                        t.getTargetXDegrees(), t.getTargetYDegrees());
            }
        }
        telemetry.addData("Buttons", gamepad1.toString());
        telemetry.update();
    }

    private void setupHardware() {
        frontLeft  = hardwareMap.get(DcMotor.class, "frontLeft");
        frontRight = hardwareMap.get(DcMotor.class, "frontRight");
        backLeft   = hardwareMap.get(DcMotor.class, "backLeft");
        backRight  = hardwareMap.get(DcMotor.class, "backRight");

        frontLeft.setDirection(DcMotorSimple.Direction.REVERSE);
        backLeft.setDirection(DcMotorSimple.Direction.REVERSE);
        for (DcMotor m : new DcMotor[]{frontLeft, frontRight, backLeft, backRight}) {
            m.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        }

        imu = hardwareMap.get(IMU.class, "imu");
        imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(
                RevHubOrientationOnRobot.LogoFacingDirection.UP,
                RevHubOrientationOnRobot.UsbFacingDirection.FORWARD)));

        limelight = hardwareMap.get(Limelight3A.class, "limelight");
        limelight.pipelineSwitch(0);
        limelight.start();
    }
}