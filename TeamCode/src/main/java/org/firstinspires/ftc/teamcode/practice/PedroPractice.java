
package org.firstinspires.ftc.teamcode.practice;

import static com.pedropathing.api.Paths.line;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;
import static com.pedropathing.ivy.commands.Commands.instant;

import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.ivy.groups.Groups;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import org.firstinspires.ftc.teamcode.mechanisms.DriveConfig;
import org.firstinspires.ftc.teamcode.mechanisms.ShootingConfig;
import org.firstinspires.ftc.teamcode.pedro.Constants;

@Autonomous(name = "Pedro Practice", group = "Practice")
public class PedroPractice extends OpMode {

    // Mechanisms
    private final DriveConfig drive = new DriveConfig();
    private final ShootingConfig shooting = new ShootingConfig();

    // Pedro follower
    private Follower follower;

    private final PoseFactory poseFactory = PoseFactory.degrees();

    // Field coordinate poses (X, Y, Heading)
    private final Pose startPose =
            poseFactory.of(82.21, 133.72, 270);

    private final Pose shootPose =
            poseFactory.of(83.06, 101.11, 270);

    private final Pose neutralPose =
            poseFactory.of(118.39, 107.62, 270);

    private final Pose parkPose =
            poseFactory.of(131.63, 44.48, 270);


    // --------------------------------
    // PATHS
    // --------------------------------

    private Path startToShoot() {

        return line(startPose, shootPose)
                .linear(startPose, shootPose);
    }

    private Path shootToNeutral() {

        return line(shootPose, neutralPose)
                .linear(shootPose, neutralPose);
    }

    private Path neutralToPark() {

        return line(neutralPose, parkPose)
                .linear(neutralPose, parkPose);
    }


    // --------------------------------
    // SHOOTER COMMAND
    // --------------------------------

    private Command shootCommand() {

        return Command.build()

                // Start the shooting state machine
                .setStart(() -> {
                    shooting.startShootingSteps();
                })

                // Update the shooting state machine
                .setExecute(() -> {
                    shooting.updateState();
                })

                // Finish when the shooting sequence reaches IDLE
                .setDone(() ->
                        shooting.shootingState ==
                                ShootingConfig.ShootingState.IDLE
                )

                // Stop mechanisms when command ends
                .setEnd(endCondition -> {
                    shooting.stopShootingSteps();
                });
    }


    // --------------------------------
    // AUTONOMOUS COMMAND GROUP
    // --------------------------------

    private Command runAuto() {

        return Groups.sequential(

                // STATE 1:
                // Drive from start to shooting position
                follow(follower, startToShoot()),


                // STATE 2:
                // Run shooter state machine
                shootCommand(),


                // STATE 3:
                // Start intake and drive to neutral simultaneously
                Groups.parallel(

                        follow(follower, shootToNeutral()),

                        instant(() -> shooting.startIntake())
                ),


                // STATE 4:
                // Stop intake
                instant(() -> shooting.stopIntake()),


                // STATE 5:
                // Drive to parking position
                follow(follower, neutralToPark()),


                // STATE 6:
                // Stop all shooting mechanisms
                instant(() -> shooting.stopShootingSteps())
        );
    }


    // --------------------------------
    // INIT
    // --------------------------------

    @Override
    public void init() {

        // Initialize mechanisms
        drive.init(hardwareMap);
        shooting.init(hardwareMap);

        // Reset Ivy scheduler
        Scheduler.reset();

        // Initialize Pedro follower
        follower = Constants.create(hardwareMap);

        // Set starting position
        follower.setPose(startPose);

        telemetry.addLine("Pedro 3 Initialized");
        telemetry.addData("Starting X", startPose.x());
        telemetry.addData("Starting Y", startPose.y());

        telemetry.update();
    }


    // --------------------------------
    // START
    // --------------------------------

    @Override
    public void start() {

        // Schedule autonomous command sequence
        Scheduler.schedule(runAuto());
    }


    // --------------------------------
    // LOOP
    // --------------------------------

    @Override
    public void loop() {

        // Update Pedro follower
        follower.update();

        // Execute Ivy scheduler
        Scheduler.execute();


        // --------------------------------
        // TELEMETRY
        // --------------------------------

        telemetry.addLine("PEDRO PATHING 3");

        telemetry.addData(
                "X Position",
                follower.pose().x()
        );

        telemetry.addData(
                "Y Position",
                follower.pose().y()
        );

        telemetry.addData(
                "Heading (Deg)",
                Math.toDegrees(follower.pose().heading())
        );

        telemetry.addLine("----------------------");

        telemetry.addData(
                "Shooter State",
                shooting.shootingState
        );

        telemetry.addData(
                "Flywheel Running",
                shooting.flywheelRunning
        );

        telemetry.addData(
                "Intake Running",
                shooting.intakeRunning
        );

        telemetry.addData(
                "Feeder Running",
                shooting.feederRunning
        );

        telemetry.addData(
                "Flywheel Velocity",
                shooting.flywheelMotor.getVelocity()
        );

        telemetry.addData(
                "Follower Busy",
                follower.isBusy()
        );

        telemetry.update();
    }


    // --------------------------------
    // STOP
    // --------------------------------

    @Override
    public void stop() {

        Scheduler.reset();

        shooting.stopShootingSteps();
    }
}
