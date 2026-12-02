package org.firstinspires.ftc.teamcode;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.RobotLog;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

@Autonomous(name="LeavePark", group="StarterBot")
//@Disabled
public class LeaveParkAuto extends OpMode
{
    public final int LAUNCHER_TARGET_VELOCITY = 1310;
    public final int LAUNCHER_MIN_VELOCITY = 1275;

    final double DRIVE_SPEED = 0.1;
    final double ROTATE_SPEED = 0.2;
    final double WHEEL_DIAMETER_MM = 96;
    final double ENCODER_TICKS_PER_REV = 537.7;
    final double TICKS_PER_MM = (ENCODER_TICKS_PER_REV / (WHEEL_DIAMETER_MM * Math.PI));
    final double TRACK_WIDTH_MM = 402;

    double intakePower = 0;

    private ElapsedTime driveTimer;
    private ElapsedTime autoTimer = new ElapsedTime();

    // Declare OpMode members.
    private DcMotor leftDrive = null;
    private DcMotor rightDrive = null;
    private DcMotorEx launcher = null;
    private DcMotor intake = null;
    private CRServo leftIntakeServo = null;
    private CRServo rightIntakeServo = null;
    private DcMotor windmill = null;

    // Original state machine enum
    private enum AutonomousState {
        LAUNCH,
        DRIVE,
        ROTATE,
        COMPLETE
    }

    // New simplified drive-only state machine enum
    private enum DriveOnlyState {
        DRIVE,
        COMPLETE
    }

    private AutonomousState autonomousState;
    private DriveOnlyState driveOnlyState;

    @Override
    public void init() {
        autonomousState = AutonomousState.LAUNCH;
        driveOnlyState = DriveOnlyState.DRIVE; // Initialize the new state machine

        leftDrive = hardwareMap.get(DcMotor.class, "left_drive");
        rightDrive = hardwareMap.get(DcMotor.class, "right_drive");
        intake = hardwareMap.get(DcMotor.class, "intake");
        launcher = hardwareMap.get(DcMotorEx.class, "launcher");
        windmill = hardwareMap.get(DcMotor.class, "windmill");
        leftIntakeServo = hardwareMap.get(CRServo.class, "left_intake_servo");
        rightIntakeServo = hardwareMap.get(CRServo.class, "right_intake_servo");

        leftDrive.setDirection(DcMotor.Direction.FORWARD);
        rightDrive.setDirection(DcMotor.Direction.REVERSE);
        launcher.setDirection(DcMotorEx.Direction.REVERSE);

        leftDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        rightDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);

        leftDrive.setZeroPowerBehavior(BRAKE);
        rightDrive.setZeroPowerBehavior(BRAKE);
        intake.setZeroPowerBehavior(BRAKE);

        launcher.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        launcher.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, new PIDFCoefficients(40, 0, 0, 12.5));

        leftIntakeServo.setPower(0);
        rightIntakeServo.setPower(0);
        windmill.setPower(0);

        rightIntakeServo.setDirection(DcMotorSimple.Direction.REVERSE);
        windmill.setDirection(DcMotorSimple.Direction.FORWARD);

        telemetry.addData("Status", "Initialized");
    }

    @Override
    public void init_loop() {
    }

    @Override
    public void start() {
        autoTimer.reset();
    }

    @Override
    public void loop() {
        // Now calling our new drive method instead of the original loop
        loopDriveOnly();

    }

    //New loop with drive only :D
    public void loopDriveOnly() {
        switch (driveOnlyState) {
            case DRIVE:
                RobotLog.ii("TEAM DEBUG", "Inside DriveOnly State DRIVE");
                // Move forward 6 inches at a slow speed
                if (drive(DRIVE_SPEED, 6, DistanceUnit.INCH, 2)) {
                    RobotLog.ii("TEAM DEBUG", "DriveOnly Drive Complete");
                    driveOnlyState = DriveOnlyState.COMPLETE;
                }
                break;
            case COMPLETE:
                rightDrive.setPower(0);
                leftDrive.setPower(0);
                RobotLog.ii("TEAM DEBUG", "Inside DriveOnly State COMPLETE");
                break;
        }
    }

    // Original drive loop gray because its not called in this program
    public void loopOriginal() {
        switch (autonomousState) {
            case LAUNCH:
                RobotLog.ii("TEAM DEBUG", "Inside Case LAUNCH");

                launch(true);
                if (autoTimer.seconds() > 2) {
                    launch(false);
                    intakePower = 0;
                    autonomousState = AutonomousState.DRIVE;
                    RobotLog.ii("TEAM DEBUG", "Inside Case Launch end of IF");
                }
                RobotLog.ii("TEAM DEBUG", "Inside Case Launch End");

                break;
            case DRIVE:
                RobotLog.ii("TEAM DEBUG", "Inside Case DRIVE");

                if (drive(DRIVE_SPEED, 12, DistanceUnit.MM, 2)) {
                    RobotLog.ii("TEAM DEBUG", "Inside Case Drive");
                    autonomousState = AutonomousState.ROTATE;
                }

                break;
            case ROTATE:
                RobotLog.ii("TEAM DEBUG", "Inside Case ROTATE");

                if (rotate(ROTATE_SPEED, 180, AngleUnit.DEGREES, 2)) {
                    autonomousState = AutonomousState.COMPLETE;
                    RobotLog.ii("TEAM DEBUG", "Inside Case ROTATE if");
                }
                break;
            case COMPLETE:
                rightDrive.setPower(0);
                leftDrive.setPower(0);
                RobotLog.ii("TEAM DEBUG", "Inside Case COMPLETE ");
                RobotLog.ii("TEAM DEBUG", "Left Drive Power Inside Case Complete" + leftDrive.getPower());
                RobotLog.ii("TEAM DEBUG", "Right Drive Power Inside Case Complete" + rightDrive.getPower());
                break;
        }
    }

    @Override
    public void stop() {
    }

    void launch(boolean input) {
        if (input) {
            launcher.setVelocity(LAUNCHER_TARGET_VELOCITY);
        } else {
            launcher.setVelocity(0);
        }

        if (input && launcher.getVelocity() > LAUNCHER_MIN_VELOCITY) {
            windmill.setPower(1);
            intakePower += 0.5;
        } else {
            windmill.setPower(0);
        }
    }

    private boolean driveInitialized = false;
    private boolean isRotateInitialized = false;
    private int leftStartPos = 0;
    private int rightStartPos = 0;

    boolean drive(double speed, double distance, DistanceUnit distanceUnit, double holdSeconds) {
        final double TOLERANCE_MM = 10;

        double distanceInMm = distanceUnit.toMm(distance);
        double relativeTicksNeeded = (distanceInMm * TICKS_PER_MM);
        double toleranceInTicks = TOLERANCE_MM * TICKS_PER_MM;

        if (!driveInitialized) {
            RobotLog.ii("TEAM DEBUG", "Inside Method Drive 8");

            leftStartPos = leftDrive.getCurrentPosition();
            rightStartPos = rightDrive.getCurrentPosition();

            int leftTarget = leftStartPos + (int) relativeTicksNeeded;
            int rightTarget = rightStartPos + (int) relativeTicksNeeded;

            leftDrive.setTargetPosition(leftTarget);
            rightDrive.setTargetPosition(rightTarget);

            leftDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            rightDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);

            leftDrive.setPower(speed);
            rightDrive.setPower(speed);

            if (driveTimer == null) {
                driveTimer = new ElapsedTime();
            } else {
                driveTimer.reset();
            }

            driveInitialized = true;
        }

        int leftCurrentPos = leftDrive.getCurrentPosition();
        int rightCurrentPos = rightDrive.getCurrentPosition();

        double currentError = Math.abs(leftDrive.getTargetPosition() + leftCurrentPos);
        boolean withinTolerance = currentError < toleranceInTicks;

        if (withinTolerance) {
            driveInitialized = false;
            leftDrive.setPower(0);
            rightDrive.setPower(0);
            RobotLog.ii("TEAM DEBUG", "DRIVE STEP COMPLETE!");
            return true;
        }
        return false;
    }

    boolean rotate(double speed, double angle, AngleUnit angleUnit, double holdSeconds) {
        final double TOLERANCE_MM = 10;
        boolean isComplete = false;
        double targetMm = angleUnit.toRadians(angle) * (TRACK_WIDTH_MM / 2);
        double leftTargetPosition = -(targetMm * TICKS_PER_MM);
        double rightTargetPosition = targetMm * TICKS_PER_MM;
        double tolerance = TOLERANCE_MM * TICKS_PER_MM;

        if (!isRotateInitialized) {
            RobotLog.ii("TEAM DEBUG", "Inside Method Rotate 8");

            leftDrive.setTargetPosition((int) leftTargetPosition);
            rightDrive.setTargetPosition((int) rightTargetPosition);

            leftDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            rightDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);

            leftDrive.setPower(speed);
            rightDrive.setPower(speed);
            isRotateInitialized = true;
        }

        int leftPos = leftDrive.getCurrentPosition();
        int rightPos = rightDrive.getCurrentPosition();

        double leftError = Math.abs(leftTargetPosition - leftPos);
        double rightError = Math.abs(rightTargetPosition - rightPos);

        if (leftError <= tolerance && rightError <= tolerance) {
            isComplete = true;
        }

        return isComplete;
    }
}