//package org.firstinspires.ftc.teamcode;
//
//import com.bylazar.configurables.annotations.Configurable;
//import com.bylazar.telemetry.PanelsTelemetry;
//import com.bylazar.telemetry.TelemetryManager;
//import com.pedropathing.follower.Follower;
//import com.pedropathing.geometry.BezierLine;
//import com.pedropathing.geometry.Pose;
//import com.pedropathing.paths.PathChain;
//import com.pedropathing.util.Timer;
//import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
//import com.qualcomm.robotcore.eventloop.opmode.OpMode;
//import com.qualcomm.robotcore.hardware.DcMotor;
//import com.qualcomm.robotcore.hardware.DcMotorEx;
//
//import org.firstinspires.ftc.teamcode.pedroPathing.Constants;
//
//@Autonomous(name = "LevelOneAutoPedro", group = "Autonomous")
//@Configurable
//public class LevelOneAutoPedro extends OpMode {
//    private TelemetryManager panelsTelemetry;
//    public Follower follower;
//    private int pathState;
//    private Paths paths;
//    private Timer actionTimer;
//
//    // motors
//    private DcMotor windmill;
//
//    private DcMotorEx launcher;
//
//
//
//    private final Pose startPose = new Pose(58, 8.5, Math.toRadians(90));
//
//    @Override
//    public void init() {
//        panelsTelemetry = PanelsTelemetry.INSTANCE.getTelemetry();
//        follower = Constants.createFollower(hardwareMap);
//        actionTimer = new Timer();
//
//        follower.setStartingPose(startPose);
//
//        paths = new Paths(follower);
//        pathState = 0;
//
//        launcher = hardwareMap.get(DcMotorEx.class, "launcher");
//        windmill = hardwareMap.get(DcMotor.class, "windmill");
//
//
//        panelsTelemetry.debug("Status", "Initialized");
//        panelsTelemetry.update(telemetry);
//    }
//
//    @Override
//    public void start() {
//        setPathState(0);
//    }
//
//    @Override
//    public void loop() {
//        follower.update();
//
//        autonomousPathUpdate();
//
//        panelsTelemetry.debug("Path State", pathState);
//        panelsTelemetry.debug("X", follower.getPose().getX());
//        panelsTelemetry.debug("Y", follower.getPose().getY());
//        panelsTelemetry.debug("Heading", Math.toDegrees(follower.getPose().getHeading()));
//        panelsTelemetry.debug("Busy", follower.isBusy());
//
//        panelsTelemetry.update(telemetry);
//    }
//
//    public static class Paths {
//        public PathChain movetohive;
//        public PathChain movegarden;
//
//        public PathChain movetoloadingzone;
//
//
//
//        public Paths(Follower follower) {
//            movetohive = follower.pathBuilder()
//                    .addPath(
//                            new BezierLine(
//                                    new Pose(55, 8.5),
//                                    new Pose(55, 23)
//
//                            )
//                    )
//                    .setLinearHeadingInterpolation(Math.toRadians(270), Math.toRadians(270))
//                    .build();
//
//            movegarden = follower.pathBuilder()
//                    .addPath(
//                            new BezierLine(
//                                    new Pose(55, 23),
//                                    new Pose(23, 8.3)
//                            )
//                    )
//                    .setLinearHeadingInterpolation(Math.toRadians(180), Math.toRadians(180))
//
//                    .build();
//
//
//
//            movetoloadingzone = follower.pathBuilder()
//                    .addPath(
//                            new BezierLine(
//                                    new Pose(23, 8.3),
//                                    new Pose(8.3, 104)
//                            )
//                    )
//                    .setLinearHeadingInterpolation(Math.toRadians(90), Math.toRadians(90))
//                    .build();
//
//
//
//
//        }
//    }
//
//    public void autonomousPathUpdate() {
//        switch (pathState) {
//            case 0:
//                if (!follower.isBusy()) {
//
//                    actionTimer.resetTimer();
//
//                    follower.setMaxPower(0.25);
//                    follower.followPath(paths.movetohive);
//                    launcher.setVelocity(1050);
//                setPathState(1);
//            }
//
//            break;
//            case 1:
//                if (!follower.isBusy()) {
//
//                    follower.setMaxPower(0.25);
//                    follower.followPath(paths.movegarden);
//                    setPathState(2);
//                }
//                break;
//
//            case 2:
//                if (!follower.isBusy()) {
//
//                    follower.setMaxPower(1.0);
//                    follower.followPath(paths.movetoloadingzone);
//
//                }
//                break;
//
//
//
//
//        }
//    }
//
//    public void setPathState(int state) {
//        pathState = state;
//        actionTimer.resetTimer();
//    }
//}