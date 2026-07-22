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

  // On ARM64, two directly consecutive stores to neighbouring non-volatile
  // primitive instance fields of the same object merge into one
  // Arm64FieldSetPair, emitted as a single STP. References (write barriers),
  // volatile fields, cross-bank neighbours (int/float) and stores separated
  // by another instruction must not merge.

  static class TwoInts {
    int a;
    int b;
  }

  static class TwoLongs {
    long a;
    long b;
  }

  static class TwoDoubles {
    double a;
    double b;
  }

  static class IntFloat {
    int a;
    float b;
  }

  static class VolInts {
    int a;
    volatile int b;
  }

  /// CHECK-START-ARM64: void Main.$noinline$setTwoInts(Main$TwoInts, int, int) instruction_simplifier_arm64 (after)
  /// CHECK:     Arm64FieldSetPair
  /// CHECK-NOT: InstanceFieldSet

  /// CHECK-START-ARM64: void Main.$noinline$setTwoInts(Main$TwoInts, int, int) disassembly (after)
  /// CHECK: stp w{{\d+}}, w{{\d+}}, [x{{\d+}}, #8]
  public static void $noinline$setTwoInts(TwoInts o, int x, int y) {
    o.a = x;
    o.b = y;
  }

  /// CHECK-START-ARM64: void Main.$noinline$setTwoIntsReversed(Main$TwoInts, int, int) instruction_simplifier_arm64 (after)
  /// CHECK:     Arm64FieldSetPair
  /// CHECK-NOT: InstanceFieldSet
  public static void $noinline$setTwoIntsReversed(TwoInts o, int x, int y) {
    o.b = y;
    o.a = x;
  }

  /// CHECK-START-ARM64: void Main.$noinline$setTwoZeros(Main$TwoInts) disassembly (after)
  /// CHECK: stp wzr, wzr, [x{{\d+}}, #8]
  public static void $noinline$setTwoZeros(TwoInts o) {
    o.a = 0;
    o.b = 0;
  }

  /// CHECK-START-ARM64: void Main.$noinline$setTwoLongs(Main$TwoLongs, long, long) disassembly (after)
  /// CHECK: stp x{{\d+}}, x{{\d+}}, [x{{\d+}}, #8]
  public static void $noinline$setTwoLongs(TwoLongs o, long x, long y) {
    o.a = x;
    o.b = y;
  }

  /// CHECK-START-ARM64: void Main.$noinline$setTwoDoubles(Main$TwoDoubles, double, double) disassembly (after)
  /// CHECK: stp d{{\d+}}, d{{\d+}}, [x{{\d+}}, #8]
  public static void $noinline$setTwoDoubles(TwoDoubles o, double x, double y) {
    o.a = x;
    o.b = y;
  }

  // int and float are neighbours of the same size but live in different
  // register banks; STP cannot mix them.

  /// CHECK-START-ARM64: void Main.$noinline$setIntFloat(Main$IntFloat, int, float) instruction_simplifier_arm64 (after)
  /// CHECK-NOT: Arm64FieldSetPair
  public static void $noinline$setIntFloat(IntFloat o, int x, float y) {
    o.a = x;
    o.b = y;
  }

  /// CHECK-START-ARM64: void Main.$noinline$setVolatile(Main$VolInts, int, int) instruction_simplifier_arm64 (after)
  /// CHECK-NOT: Arm64FieldSetPair
  public static void $noinline$setVolatile(VolInts o, int x, int y) {
    o.a = x;
    o.b = y;
  }

  public static void $noinline$nop() {}

  /// CHECK-START-ARM64: void Main.$noinline$setWithCallBetween(Main$TwoInts, int, int) instruction_simplifier_arm64 (after)
  /// CHECK-NOT: Arm64FieldSetPair
  public static void $noinline$setWithCallBetween(TwoInts o, int x, int y) {
    o.a = x;
    $noinline$nop();
    o.b = y;
  }

  /// CHECK-START-ARM64: void Main.$noinline$setDifferentObjects(Main$TwoInts, Main$TwoInts, int, int) instruction_simplifier_arm64 (after)
  /// CHECK-NOT: Arm64FieldSetPair
  public static void $noinline$setDifferentObjects(TwoInts p, TwoInts q, int x, int y) {
    p.a = x;
    q.b = y;
  }

  static void check(boolean condition, String message) {
    if (!condition) {
      throw new Error(message);
    }
  }

  public static void main(String[] args) {
    TwoInts ints = new TwoInts();
    $noinline$setTwoInts(ints, 11, 22);
    check(ints.a == 11 && ints.b == 22, "setTwoInts stored wrong values");

    $noinline$setTwoIntsReversed(ints, 33, 44);
    check(ints.a == 33 && ints.b == 44, "setTwoIntsReversed stored wrong values");

    $noinline$setTwoZeros(ints);
    check(ints.a == 0 && ints.b == 0, "setTwoZeros stored wrong values");

    TwoLongs longs = new TwoLongs();
    $noinline$setTwoLongs(longs, 0x123456789abcdef0L, -2L);
    check(longs.a == 0x123456789abcdef0L && longs.b == -2L, "setTwoLongs stored wrong values");

    TwoDoubles doubles = new TwoDoubles();
    $noinline$setTwoDoubles(doubles, 1.5, -2.5);
    check(doubles.a == 1.5 && doubles.b == -2.5, "setTwoDoubles stored wrong values");

    IntFloat intFloat = new IntFloat();
    $noinline$setIntFloat(intFloat, 7, 8.5f);
    check(intFloat.a == 7 && intFloat.b == 8.5f, "setIntFloat stored wrong values");

    VolInts vol = new VolInts();
    $noinline$setVolatile(vol, 9, 10);
    check(vol.a == 9 && vol.b == 10, "setVolatile stored wrong values");

    $noinline$setWithCallBetween(ints, 55, 66);
    check(ints.a == 55 && ints.b == 66, "setWithCallBetween stored wrong values");

    TwoInts other = new TwoInts();
    $noinline$setDifferentObjects(ints, other, 77, 88);
    check(ints.a == 77 && other.b == 88, "setDifferentObjects stored wrong values");

    System.out.println("passed");
  }
}
