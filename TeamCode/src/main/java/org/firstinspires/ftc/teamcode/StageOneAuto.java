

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


@Autonomous(name="StarterBotAuto", group="StarterBot")
//@Disabled
public class StageOneAuto extends OpMode
{
    /*
     * These two variables are used to control the velocity of the launcher motor.
     * They are both in encoder ticks per second. The motors we use in the FIRST Tech Challenge
     * have encoders with a resolution of 28 ticks per revolution. We can convert this to RPM
     * by dividing the value by 28, to get to revolutions per second, before multiplying by 60
     * to get revolutions per minute.
     * We pass the target velocity variable to our motor to set the goal. We use the min velocity
     * in the launch() function to only run the windmill servo when the motor is spinning fast
     * enough to make a successful throw.
     */
    public final int LAUNCHER_TARGET_VELOCITY = 1340;
    public final int LAUNCHER_MIN_VELOCITY = 1310;

    /*
     * Here we capture a few variables used in driving the robot. DRIVE_SPEED and ROTATE_SPEED
     * are from 0-1, with 1 being full speed. Encoder ticks per revolution is specific to the motor
     * ratio that we use in the kit; if you're using a different motor, this value can be found on
     * the product page for the motor you're using.
     * Track width is the distance between the center of the drive wheels on either side of the
     * robot. Track width is used to determine the amount of linear distance each wheel needs to
     * travel to create a specified rotation of the robot.
     */
    final double DRIVE_SPEED = 0.5;
    final double ROTATE_SPEED = 0.2;
    final double WHEEL_DIAMETER_MM = 96;
    final double ENCODER_TICKS_PER_REV = 537.7;
    final double TICKS_PER_MM = (ENCODER_TICKS_PER_REV / (WHEEL_DIAMETER_MM * Math.PI));
    final double TRACK_WIDTH_MM = 402;


    // Create a variable to set to the intake.
    double intakePower = 0;

    /*
     * Here we create a timer which we use in our drive function, and a timer to control the flow
     * of our auto as a whole.
     */
    private ElapsedTime driveTimer ;
    private ElapsedTime autoTimer = new ElapsedTime();

    // Declare OpMode members.
    private DcMotor leftDrive = null;
    private DcMotor rightDrive = null;
    private DcMotorEx launcher = null;
    private DcMotor intake = null;
    private CRServo leftIntakeServo = null;
    private CRServo rightIntakeServo = null;
    private CRServo windmillServo = null;

    /*
     * TECH TIP: State Machines
     * We use "state machines" in a few different ways in this auto. The first step of a state
     * machine is creating an enum that captures the different "states" that our code can be in.
     * The core advantage of a state machine is that it allows us to continue to loop through code,
     * and only run the bits of code we need to at different times. This state machine is called the
     * "AutonomousState." It reflects the current state of our auto.
     * It starts at LAUNCH, and we can use higher level code to cycle through these states.
     * This allows us to write functions and autonomous routines in a way that avoids
     * loops within loops, and "waits."
     */
    private enum AutonomousState {
        LAUNCH,
        DRIVE,
        ROTATE,
        COMPLETE
    }

    /*
     * Here we create the instance of AutonomousState that we use in code. This creates a unique
     * object which can store the current condition of the shooter. In other applications,
     * you may have multiple copies of the same enum which have different names.
     * Here we just have one.
     */
    private AutonomousState autonomousState;

    /*
     * This code runs ONCE when the driver hits INIT.
     */
    @Override
    public void init() {
        /*
         * Here we set the first step of our autonomous state machine by setting
         * autonomousState = AutonomousState.LAUNCH. Later in our code, we will progress through
         * the state machine by moving to other enum members.
         * We do the same for our launcher state machine, setting it to IDLE before we use it later.
         */
        autonomousState = AutonomousState.DRIVE;
        //YOOOOOOOOOOOO HERE IS WHERE AUTONOMOUSSTATE IS FIRST ASSIGNED, ITS HERE, TYPE PINEAPPLE TO FIND ME

        /*
         * Initialize the hardware variables. Note that the strings used here as parameters
         * to 'get' must correspond to the names assigned during the robot configuration
         * step (using the FTC Robot Controller app on the driver's station).
         */
        leftDrive = hardwareMap.get(DcMotor.class, "left_drive");
        rightDrive = hardwareMap.get(DcMotor.class, "right_drive");
        intake = hardwareMap.get(DcMotor.class, "intake");
        launcher = hardwareMap.get(DcMotorEx.class, "launcher");
        windmillServo = hardwareMap.get(CRServo.class, "windmill");
        leftIntakeServo = hardwareMap.get(CRServo.class, "left_intake_servo");
        rightIntakeServo = hardwareMap.get(CRServo.class, "right_intake_servo");

        /*
         * To drive forward, most robots need the motor on one side to be reversed,
         * because the axles point in opposite directions. Pushing the left stick forward
         * MUST make robot go forward. So adjust these two lines based on your first test drive.
         * Note: The settings here assume direct drive on left and right wheels. Gear
         * Reduction or 90 Deg drives may require direction flips
         */
        leftDrive.setDirection(DcMotor.Direction.FORWARD);
        rightDrive.setDirection(DcMotor.Direction.REVERSE);
        launcher.setDirection(DcMotorEx.Direction.REVERSE);

        /*
         * Here we reset the encoders on our drive motors before we start moving.
         */
        leftDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        rightDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);

        /*
         * Setting zeroPowerBehavior to BRAKE enables a "brake mode." This causes the motor to
         * slow down much faster when it is coasting. This creates a much more controllable
         * drivetrain, as the robot stops much quicker.
         */
        leftDrive.setZeroPowerBehavior(BRAKE);
        rightDrive.setZeroPowerBehavior(BRAKE);
        intake.setZeroPowerBehavior(BRAKE);

        /*
         * Here we set our launcher to the RUN_USING_ENCODER runmode.
         * If you notice that you have no control over the velocity of the motor, it just jumps
         * right to a number much higher than your set point, make sure that your encoders are plugged
         * into the port right beside the motor itself. And that the motors polarity is consistent
         * through any wiring.
         */
        launcher.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        launcher.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, new PIDFCoefficients(40, 0, 0, 12.5));

        /*
         * set Feeders to an initial value to initialize the servo controller
         */
        leftIntakeServo.setPower(0);
        rightIntakeServo.setPower(0);
        windmillServo.setPower(0);

        /*
         * Much like our drivetrain motors, we set the right intake servo to reverse so that both
         * servos work to pull elements into the intake.
         */
        rightIntakeServo.setDirection(DcMotorSimple.Direction.REVERSE);
        windmillServo.setDirection(DcMotorSimple.Direction.REVERSE);

        // Tell the driver that initialization is complete.
        telemetry.addData("Status", "Initialized");
    }

    /*
     * This code runs REPEATEDLY after the driver hits INIT, but before they hit START.
     */
    @Override
    public void init_loop() {
    }

    /*
     * This code runs ONCE when the driver hits START.
     */
    @Override
    public void start() {
        autoTimer.reset();
    }

    /*
     * This code runs REPEATEDLY after the driver hits START but before they hit STOP.  THE ONE BELOW |
     *                                                                                                |
     *                                                                                                V
     */
    @Override
    public void loop() {
        /*
         * TECH TIP: Switch Statements
         * switch statements are an excellent way to take advantage of an enum. They work very
         * similarly to a series of "if" statements, but allow for cleaner and more readable code.
         * We switch between each enum member and write the code that should run when our enum
         * reflects that state. We end each case with "break" to skip out of checking the rest
         * of the members of the enum for a match, since if we find the "break" line in one case,
         * we know our enum isn't reflecting a different state.
         */
        switch (autonomousState) {
           case LAUNCH:
                RobotLog.ii("TEAM DEBUG", "Inside Case LAUNCH");

                launch(true);
                if(autoTimer.seconds() > 10){
                    launch(false);
                    intakePower = 0;
                    autonomousState = AutonomousState.COMPLETE;
                    RobotLog.ii("TEAM DEBUG", "Inside Case Launch end of IF");

                }            RobotLog.ii("TEAM DEBUG", "Inside Case Launch End");
                break;
            case DRIVE:
                // If +120  robot moves backward.
                // If -120  robot moves forward.
                RobotLog.ii("TEAM DEBUG", "Inside Case DRIVE");

                if(drive(DRIVE_SPEED, 180, DistanceUnit.MM, 2)){

                    RobotLog.ii("TEAM DEBUG", "Inside Case Drive");
                    autonomousState = AutonomousState.LAUNCH;
                }

                break;
            case ROTATE:
                RobotLog.ii("TEAM DEBUG", "Inside Case ROTATE");

                if(rotate(ROTATE_SPEED, 180, AngleUnit.DEGREES, 2)){
                    autonomousState = AutonomousState.COMPLETE;
                    RobotLog.ii("TEAM DEBUG", "Inside Case ROTATE if");
                }
                break;
            case COMPLETE:
                rightDrive.setPower(0);
                leftDrive.setPower(0);
                RobotLog.ii("TEAM DEBUG", "Inside Case COMPLETE ");
                RobotLog.ii("TEAM DEBUG", "Left Drive Power Inside Case Complete" +leftDrive.getPower());
                RobotLog.ii("TEAM DEBUG", "Right Drive Power Inside Case Complete" +rightDrive.getPower());
                break;
        }

        intake.setPower(intakePower);

        /*i
         * Here is our telemetry that keeps us informed of what is going on in the robot. Since this
         * part of the code exists outside of our switch statement, it will run once every loop.
         * No matter what state our robot is in. This is the huge advantage of using state machines.
         * We can have code inside of our state machine that runs only when necessary, and code
         * after the last "case" that runs every loop. This means we can avoid a lot of
         * "copy-and-paste" that non-state machine autonomous routines fall into.
         ****************************************************
         */
        telemetry.addData("AutoState", autonomousState);
        telemetry.addData("Motor Current Positions", "left (%d), right (%d)",
                leftDrive.getCurrentPosition(), rightDrive.getCurrentPosition());
        telemetry.addData("Motor Target Positions", "left (%d), right (%d)",
                leftDrive.getTargetPosition(), rightDrive.getTargetPosition());
        telemetry.update();
    }

    /*
     * This code runs ONCE after the driver hits STOP.
     */
    @Override
    public void stop() {
    }

    void launch(boolean input) {
        if (input) {
            launcher.setVelocity(LAUNCHER_TARGET_VELOCITY);
        } else {
            launcher.setVelocity(0);
        }

        if (input && launcher.getVelocity() > LAUNCHER_MIN_VELOCITY + 15) {

            windmillServo.setPower(1);
            intakePower += 0.5;
        } else {
            windmillServo.setPower(0);
        }
    }

    // Place these three tracking variables at the very top of your class (outside any methods)
    private boolean driveInitialized = false;

    private boolean isRotateInitialized = false;
    private int leftStartPos = 0;
    private int rightStartPos = 0;

    boolean drive(double speed, double distance, DistanceUnit distanceUnit, double holdSeconds) {
        final double TOLERANCE_MM = 10;


        // --- Log Calculated Target Variables ---
        double distanceInMm = distanceUnit.toMm(distance);
        double relativeTicksNeeded = (distanceInMm * TICKS_PER_MM);
        double toleranceInTicks = TOLERANCE_MM * TICKS_PER_MM;



        // FIRST INITIALIZATION RUN ONLY: Run this once when entering the state
        if (!driveInitialized) {
            RobotLog.ii("TEAM DEBUG", "Inside Method Drive 8");

            // --- Log Input Parameters ---
            RobotLog.ii("TEAM DEBUG", "Param - speed: " + speed);
            RobotLog.ii("TEAM DEBUG", "Param - distance: " + distance);
            RobotLog.ii("TEAM DEBUG", "Param - distanceUnit: " + distanceUnit.name());
            RobotLog.ii("TEAM DEBUG", "Param - holdSeconds: " + holdSeconds);
            RobotLog.ii("TEAM DEBUG", "Calc - distanceInMm: " + distanceInMm);
            RobotLog.ii("TEAM DEBUG", "Calc - TICKS_PER_MM: " + TICKS_PER_MM);
            RobotLog.ii("TEAM DEBUG", "Calc - relativeTicksNeeded ticks: " + relativeTicksNeeded);
            RobotLog.ii("TEAM DEBUG", "Tolerance - TOLERANCE_MM: " + TOLERANCE_MM);
            RobotLog.ii("TEAM DEBUG", "Tolerance - toleranceInTicks: " + toleranceInTicks);

            // Capture starting positions right where the robot is standing
            leftStartPos = leftDrive.getCurrentPosition();
            rightStartPos = rightDrive.getCurrentPosition();

            // Calculate the absolute target by adding relative ticks to our start position


            int leftTarget = leftStartPos - (int) relativeTicksNeeded;
            int rightTarget = rightStartPos - (int) relativeTicksNeeded;

            leftDrive.setTargetPosition(leftTarget);
            rightDrive.setTargetPosition(rightTarget);

            leftDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            rightDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);

            leftDrive.setPower(speed);
            rightDrive.setPower(speed);

            // Start or reset the timer ONCE, instead of recreating it continuously
            if (driveTimer == null) {
                driveTimer = new ElapsedTime();
            } else {
                driveTimer.reset();
            }

            driveInitialized = true;
            RobotLog.ii("TEAM DEBUG", "INIT DRIVE - Left Start: " + leftStartPos + " Target: " + leftTarget);
            RobotLog.ii("TEAM DEBUG", "INIT DRIVE - Right Start: " + rightStartPos + " Target: " + rightTarget);
            RobotLog.ii("TEAM DEBUG", "Left Drive Power Inside Method Drive: " + leftDrive.getPower());
            RobotLog.ii("TEAM DEBUG", "Right Drive Power Inside Method Drive: " + rightDrive.getPower());

        }

        // --- The following checks run on EVERY single loop cycle ---
        int leftCurrentPos = leftDrive.getCurrentPosition();
        int rightCurrentPos = rightDrive.getCurrentPosition();
        RobotLog.ii("TEAM DEBUG", "Motor Live - leftDrive Current Position: " + leftCurrentPos);
        RobotLog.ii("TEAM DEBUG", "Motor Live - rightDrive Current Position: " + rightCurrentPos);

        // Measure distance remaining to the targeted positions
        double currentError = Math.abs(leftDrive.getTargetPosition() + leftCurrentPos);
        boolean withinTolerance = currentError < toleranceInTicks;

        RobotLog.ii("TEAM DEBUG", "Tolerance - currentError in ticks: " + currentError);
        RobotLog.ii("TEAM DEBUG", "Tolerance - Is within tolerance?: " + withinTolerance);

        // Hold-seconds logic: reset timer if we aren't close enough to the target yet
//        if (!withinTolerance) {
//            driveTimer.reset();
//        } else {
//            RobotLog.ii("TEAM DEBUG", "Timer Actions - Robot within tolerance. driveTimer counting up!");
//        }


//        double elapsedSeconds = driveTimer.seconds();
//        boolean isConditionMet = elapsedSeconds > holdSeconds;
//        RobotLog.ii("TEAM DEBUG", "Timer Status - driveTimer.seconds: " + elapsedSeconds + " | Target holdSeconds: " + holdSeconds);
//        RobotLog.ii("TEAM DEBUG", "Return Status - Is drive execution complete?: " + isConditionMet);

        // CLEANUP: Reset initialization flags when the move is fully complete
//        if (withinTolerance || isConditionMet) {
        if (withinTolerance) {
            driveInitialized = false;
            leftDrive.setPower(0);
            rightDrive.setPower(0);
            RobotLog.ii("TEAM DEBUG", "DRIVE STEP COMPLETE!");
            return true;
        }
        return false;
    }


    /**
     * @param speed From 0-1
     * @param angle the amount that the robot should rotate
     * @param angleUnit the unit that angle is in
     * @param holdSeconds the number of seconds to wait at position before returning true.
     * @return True if the motors are within tolerance of the target position for more than
     *         holdSeconds. False otherwise.
     */
    boolean rotate(double speed, double angle, AngleUnit angleUnit, double holdSeconds) {
        final double TOLERANCE_MM = 10;
        boolean isComplete = false;
        double targetMm = angleUnit.toRadians(angle) * (TRACK_WIDTH_MM / 2);
        double leftTargetPosition =  -(targetMm * TICKS_PER_MM);
        double rightTargetPosition = targetMm * TICKS_PER_MM;
        double tolerance  = TOLERANCE_MM * TICKS_PER_MM;
        if (!isRotateInitialized) {
            RobotLog.ii("TEAM DEBUG", "Inside Method Rotate 8");
            RobotLog.ii("TEAM DEBUG", "Param - speed: " + speed);
            RobotLog.ii("TEAM DEBUG", "Param - angle: " + angle);
            RobotLog.ii("TEAM DEBUG", "Param - angleUnit: " + angleUnit.name());
            RobotLog.ii("TEAM DEBUG", "Param - holdSeconds: " + holdSeconds);

            /*
             * Here we establish the number of mm that our drive wheels need to cover to create the
             * requested angle. We use radians here because it makes the math much easier.
             * Our robot will have rotated one radian when the wheels of the robot have driven
             * 1/2 of the track width of our robot in a circle. This is also the radius of the circle
             * that the robot tracks when it is rotating. So, to find the number of mm that our wheels
             * need to travel, we just need to multiply the requested angle in radians by the radius
             * of our turning circle.
             */


            /*
             * We need to set the left motor to the inverse of the target so that we rotate instead
             * of driving straight.
             */


            RobotLog.ii("TEAM DEBUG", "Calc - targetMm: " + targetMm);
            RobotLog.ii("TEAM DEBUG", "Calc - leftTargetPosition ticks: " + leftTargetPosition);
            RobotLog.ii("TEAM DEBUG", "Calc - rightTargetPosition ticks: " + rightTargetPosition);
            RobotLog.ii("TEAM DEBUG", "Tolerance - toleranceInTicks: " + tolerance);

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
        RobotLog.ii("TEAM DEBUG", "Motor Live - leftDrive Current Position: " + leftPos);
        RobotLog.ii("TEAM DEBUG", "Motor Live - rightDrive Current Position: " + rightPos);

        double leftError = Math.abs(leftTargetPosition - leftPos);
        double rightError = Math.abs(rightTargetPosition - rightPos);
        RobotLog.ii("TEAM DEBUG", "Tolerance - current error in LEFT ticks: " + leftError);
        RobotLog.ii("TEAM DEBUG", "Tolerance - current error in RIGHT ticks: " + rightError);

        if(leftError > tolerance){
            RobotLog.ii("TEAM DEBUG", "Rotate - leftError outside tolerance");
//            driveTimer.reset();
        } else {
            //        boolean isComplete = (driveTimer.seconds() > holdSeconds);
            isComplete = true;
            RobotLog.ii("TEAM DEBUG", "Rotate - leftError inside tolerance");
        }

        if(rightError > tolerance){
            RobotLog.ii("TEAM DEBUG", "Rotate - rightError outside tolerance");
//            driveTimer.reset();
        } else {
            //        boolean isComplete = (driveTimer.seconds() > holdSeconds);
            isComplete = true;
            RobotLog.ii("TEAM DEBUG", "Rotate - rightError inside tolerance");
        }

        RobotLog.ii("TEAM DEBUG", "Rotate - is rotate complete?: " + isComplete);

        return isComplete;
    }
}