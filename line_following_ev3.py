"""
Line Following Code for Lego FLL Robotics - EV3 (ev3dev / pybricks-micropython)
================================================================================
PID line follower for the EV3 brick.

Hardware Setup:
  - Left motor:   Port B
  - Right motor:  Port C
  - Color sensor: Port S1 (pointed down at floor, ~1 cm from surface)

Works with:
  - ev3dev2 (Python 3):         `pip install python-ev3dev2`
  - Pybricks MicroPython EV3:   adjust imports from pybricks.ev3devices

Tuning Guide:
  - Start Kp=1.0, Ki=0.0, Kd=0.0; robot should follow crudely
  - Raise Kp until oscillation, then back off ~20%
  - Raise Kd to smooth oscillation (try Kd = 5–8x Kp)
  - Add small Ki (0.001–0.05) only if robot consistently drifts off
"""

from ev3dev2.motor  import LargeMotor, OUTPUT_B, OUTPUT_C, SpeedPercent
from ev3dev2.sensor import INPUT_1
from ev3dev2.sensor.lego import ColorSensor
from ev3dev2.button import Button
from time import time, sleep

# ── Hardware ─────────────────────────────────────────────────────────────────
left_motor   = LargeMotor(OUTPUT_B)
right_motor  = LargeMotor(OUTPUT_C)
color_sensor = ColorSensor(INPUT_1)
btn          = Button()

color_sensor.mode = "COL-REFLECT"   # raw reflection 0–100

# ── PID Constants ─────────────────────────────────────────────────────────────
BASE_SPEED = 30    # % motor power (20–50 works well for FLL tables)
Kp         = 0.8
Ki         = 0.005
Kd         = 4.0

# ── Calibration ───────────────────────────────────────────────────────────────
def calibrate():
    """
    Manual calibration: slowly rotate over the line for 3 seconds
    and record min (black) and max (white) reflection values.
    """
    print("Starting calibration — slowly drive over the line...")
    sleep(1)

    samples = []
    t_end   = time() + 3.0

    # Wiggle back and forth while recording
    left_motor.run_forever(speed_sp=100)
    right_motor.run_forever(speed_sp=-100)

    while time() < t_end:
        samples.append(color_sensor.reflected_light_intensity)
        sleep(0.02)

    left_motor.stop()
    right_motor.stop()

    black_val = min(samples)
    white_val = max(samples)
    target    = (black_val + white_val) / 2

    print(f"Calibration done: black={black_val}, white={white_val}, target={target:.1f}")
    return target


# ── PID Line Follower ─────────────────────────────────────────────────────────
def follow_line(duration_s=5.0, target=50):
    """
    Follow the right edge of a black line for `duration_s` seconds.

    Args:
        duration_s: Seconds to run (0 = run until button pressed).
        target:     Reflection setpoint (midpoint between black & white).
    """
    integral   = 0.0
    last_error = 0.0
    t_end      = time() + duration_s if duration_s > 0 else float("inf")

    while time() < t_end:
        if btn.any():           # any EV3 button = emergency stop
            break

        current    = color_sensor.reflected_light_intensity
        error      = target - current

        integral  += error
        integral   = max(-200, min(200, integral))   # anti-windup

        derivative = error - last_error
        last_error = error

        correction = (Kp * error) + (Ki * integral) + (Kd * derivative)

        left_pct  = BASE_SPEED + correction
        right_pct = BASE_SPEED - correction

        # Clamp to [-100, 100]
        left_pct  = max(-100, min(100, left_pct))
        right_pct = max(-100, min(100, right_pct))

        left_motor.run_forever(speed_sp=left_pct  * 10)   # ev3dev uses -1000..1000
        right_motor.run_forever(speed_sp=right_pct * 10)

        sleep(0.01)   # 10 ms loop

    left_motor.stop(stop_action="brake")
    right_motor.stop(stop_action="brake")


# ── Intersection / Line-End Detection ────────────────────────────────────────
def follow_line_to_intersection(target=50, timeout_s=10.0):
    """
    Follow until the sensor reads nearly solid black (intersection / T-junction).

    Returns: True if intersection found, False if timed out.
    """
    INTERSECTION_THRESHOLD = 15
    integral   = 0.0
    last_error = 0.0
    t_end      = time() + timeout_s

    while time() < t_end:
        current = color_sensor.reflected_light_intensity

        if current < INTERSECTION_THRESHOLD:
            left_motor.stop(stop_action="brake")
            right_motor.stop(stop_action="brake")
            return True

        error      = target - current
        integral  += error
        integral   = max(-200, min(200, integral))
        derivative = error - last_error
        last_error = error

        correction = (Kp * error) + (Ki * integral) + (Kd * derivative)
        left_motor.run_forever(speed_sp=(BASE_SPEED + correction) * 10)
        right_motor.run_forever(speed_sp=(BASE_SPEED - correction) * 10)
        sleep(0.01)

    left_motor.stop(stop_action="brake")
    right_motor.stop(stop_action="brake")
    return False


# ── Main Program ──────────────────────────────────────────────────────────────
if __name__ == "__main__":
    TARGET = 50   # adjust to your floor surface; use calibrate() to find this

    # Calibrate automatically (optional — comment out if values are known)
    # TARGET = calibrate()

    follow_line(duration_s=5.0, target=TARGET)
