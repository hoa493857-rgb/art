/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

public class Main {

  // The ARM64 parallel move resolver pairs two register->stack (or
  // stack->register) moves of neighbouring stack slots into one STP (LDP).
  // Stack-passed call arguments are the deterministic case: with more than 7
  // core (8 FP) arguments the remaining ones are stored to adjacent outgoing
  // stack slots.

  public static int $noinline$sum9(int a, int b, int c, int d, int e, int f, int g, int h,
                                   int i) {
    return a + b + c + d + e + f + g + h + i;
  }

  public static double $noinline$sum10d(double a, double b, double c, double d, double e,
                                        double f, double g, double h, double i, double j) {
    return a + b + c + d + e + f + g + h + i + j;
  }

  // The 8th and 9th int arguments are passed on the stack; both come from
  // core registers, so they must be stored as one STP.

  /// CHECK-START-ARM64: int Main.$noinline$stpArgs(int, int) disassembly (after)
  /// CHECK: stp w{{\d+}}, w{{\d+}}, {{\[sp.*}}
  public static int $noinline$stpArgs(int a, int b) {
    return $noinline$sum9(a, b, a, b, a, b, a, b, a);
  }

  // Zero constants are stored as WZR (never materialized), so two zero
  // stack arguments must be stored as one STP of WZR.

  /// CHECK-START-ARM64: int Main.$noinline$stpZeroArgs(int) disassembly (after)
  /// CHECK: stp wzr, wzr, {{\[sp.*}}
  public static int $noinline$stpZeroArgs(int a) {
    return $noinline$sum9(a, a, a, a, a, a, a, 0, 0);
  }

  // The 9th and 10th double arguments are passed on the stack; both come
  // from FP registers, so they must be stored as one STP of D registers.

  /// CHECK-START-ARM64: double Main.$noinline$stpDoubleArgs(double, double) disassembly (after)
  /// CHECK: stp d{{\d+}}, d{{\d+}}, {{\[sp.*}}
  public static double $noinline$stpDoubleArgs(double a, double b) {
    return $noinline$sum10d(a, b, a, b, a, b, a, b, a, b);
  }

  public static void main(String[] args) {
    int ints = $noinline$stpArgs(1, 2);
    if (ints != 13) {
      throw new Error("stpArgs: expected 13, got " + ints);
    }
    int zeros = $noinline$stpZeroArgs(3);
    if (zeros != 21) {
      throw new Error("stpZeroArgs: expected 21, got " + zeros);
    }
    double doubles = $noinline$stpDoubleArgs(1.5, 2.5);
    if (doubles != 20.0) {
      throw new Error("stpDoubleArgs: expected 20.0, got " + doubles);
    }
    System.out.println("passed");
  }
}
