"""
Line Following Code for Lego FLL Robotics - SPIKE Prime
========================================================
Uses a PID controller for smooth, accurate line following.

Hardware Setup:
  - Left motor:   Port A
  - Right motor:  Port B
  - Color sensor: Port C (pointed down at floor)

The robot follows the RIGHT EDGE of a black line on a white surface.
To follow the LEFT edge, flip the sign of the error variable.

Tuning Guide:
  - Start with Kp=1.0, Ki=0.0, Kd=0.0 (pure proportional)
  - Increase Kp until robot oscillates, then back off slightly
  - Add Kd to dampen oscillation (typically Kd = 5-10x Kp)
  - Add small Ki only if steady-state error persists
"""

from pybricks.hubs import PrimeHub
from pybricks.pupdevices import Motor, ColorSensor
from pybricks.parameters import Port, Direction, Color
from pybricks.tools import wait, StopWatch

# ── Hardware ─────────────────────────────────────────────────────────────────
hub          = PrimeHub()
left_motor   = Motor(Port.A, Direction.COUNTERCLOCKWISE)
right_motor  = Motor(Port.B, Direction.CLOCKWISE)
color_sensor = ColorSensor(Port.C)

# ── PID Constants (tune these for your robot) ────────────────────────────────
BASE_SPEED   = 300   # deg/s — drive speed (200–500 works well for FLL)
Kp           = 1.2   # Proportional gain
Ki           = 0.01  # Integral gain  (start at 0, add carefully)
Kd           = 6.0   # Derivative gain

# ── Calibration ──────────────────────────────────────────────────────────────
# Place robot on WHITE surface, then on BLACK line to calibrate.
def calibrate():
    """Auto-calibrate white and black reflection values."""
    hub.speaker.beep(440, 200)
    wait(200)

    print("Place sensor over WHITE surface...")
    hub.light.on(Color.GREEN)
    wait(2000)
    white_val = color_sensor.reflection()

    hub.speaker.beep(880, 200)
    wait(200)

    print("Place sensor over BLACK line...")
    hub.light.on(Color.RED)
    wait(2000)
    black_val = color_sensor.reflection()

    hub.light.on(Color.WHITE)
    hub.speaker.beep(660, 300)

    # Target = midpoint between black and white (the edge)
    target = (white_val + black_val) / 2
    print(f"White={white_val}, Black={black_val}, Target={target}")
    return target, white_val, black_val


# ── PID Line Follower ─────────────────────────────────────────────────────────
def follow_line(duration_ms=5000, target=None):
    """
    Follow a line for a given duration using PID control.

    Args:
        duration_ms: How long to follow the line (milliseconds).
                     Use 0 to run indefinitely until a button is pressed.
        target:      Reflection setpoint. If None, uses midpoint of 50.
    """
    if target is None:
        target = 50  # default midpoint; replace with calibrated value

    integral   = 0.0
    last_error = 0.0
    timer      = StopWatch()

    left_motor.reset_angle(0)
    right_motor.reset_angle(0)

    while True:
        # ── Stop conditions ───────────────────────────────────────────────
        if duration_ms > 0 and timer.time() >= duration_ms:
            break
        if hub.buttons.pressed():          # press any button to stop
            break

        # ── PID calculation ───────────────────────────────────────────────
        current    = color_sensor.reflection()
        error      = target - current      # positive = robot drifted left of line

        integral  += error
        integral   = max(-100, min(100, integral))   # anti-windup clamp

        derivative = error - last_error
        last_error = error

        correction = (Kp * error) + (Ki * integral) + (Kd * derivative)

        # ── Motor commands ────────────────────────────────────────────────
        left_speed  = BASE_SPEED + correction
        right_speed = BASE_SPEED - correction

        # Clamp to safe motor range
        left_speed  = max(-1000, min(1000, left_speed))
        right_speed = max(-1000, min(1000, right_speed))

        left_motor.run(left_speed)
        right_motor.run(right_speed)

        wait(10)   # 10 ms loop (~100 Hz)

    # ── Stop motors ───────────────────────────────────────────────────────
    left_motor.brake()
    right_motor.brake()


# ── Intersection Detection ────────────────────────────────────────────────────
def follow_line_to_intersection(target=50, timeout_ms=10000):
    """
    Follow the line and STOP when a full black intersection is detected
    (useful for navigating to mission areas in FLL).

    Returns: True if intersection found, False if timed out.
    """
    integral   = 0.0
    last_error = 0.0
    timer      = StopWatch()

    # A low reflection value across the sensor = intersection / T-junction
    INTERSECTION_THRESHOLD = 15

    while timer.time() < timeout_ms:
        current    = color_sensor.reflection()

        # Detect intersection (very dark reading)
        if current < INTERSECTION_THRESHOLD:
            left_motor.brake()
            right_motor.brake()
            return True

        error      = target - current
        integral  += error
        integral   = max(-100, min(100, integral))
        derivative = error - last_error
        last_error = error

        correction = (Kp * error) + (Ki * integral) + (Kd * derivative)

        left_motor.run(BASE_SPEED + correction)
        right_motor.run(BASE_SPEED - correction)
        wait(10)

    left_motor.brake()
    right_motor.brake()
    return False   # timed out


# ── Main Program ──────────────────────────────────────────────────────────────
if __name__ == "__main__":
    # Option 1: Use calibration
    # target, white_val, black_val = calibrate()
    # follow_line(duration_ms=5000, target=target)

    # Option 2: Hard-coded target (common in competition — saves time)
    TARGET = 50    # adjust based on your surface
    follow_line(duration_ms=5000, target=TARGET)
