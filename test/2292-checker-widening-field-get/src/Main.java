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

  // On ARM64, a get of a non-volatile int8/int16/int32 instance field whose
  // only use is a conversion to long merges into one Arm64WideningFieldGet,
  // emitted as a single sign-extending LDRSB/LDRSH/LDRSW into an X register.
  // Volatile fields (LDAR has no sign-extending form), char fields (they
  // zero-extend), static fields, and gets with other users or environment
  // uses must not merge.

  static class IntHolder {
    int f;
  }

  static class ByteHolder {
    byte f;
  }

  static class ShortHolder {
    short f;
  }

  static class CharHolder {
    char f;
  }

  static class VolHolder {
    volatile int f;
  }

  static int staticInt;
  static int sink;

  /// CHECK-START-ARM64: long Main.$noinline$getInt(Main$IntHolder) instruction_simplifier_arm64 (after)
  /// CHECK:     Arm64WideningFieldGet
  /// CHECK-NOT: InstanceFieldGet
  /// CHECK-NOT: TypeConversion

  /// CHECK-START-ARM64: long Main.$noinline$getInt(Main$IntHolder) disassembly (after)
  /// CHECK:     ldrsw x{{\d+}}, [x{{\d+}}, #8]
  /// CHECK-NOT: sxtw
  public static long $noinline$getInt(IntHolder o) {
    return o.f;
  }

  /// CHECK-START-ARM64: long Main.$noinline$getByte(Main$ByteHolder) instruction_simplifier_arm64 (after)
  /// CHECK:     Arm64WideningFieldGet
  /// CHECK-NOT: InstanceFieldGet
  /// CHECK-NOT: TypeConversion

  /// CHECK-START-ARM64: long Main.$noinline$getByte(Main$ByteHolder) disassembly (after)
  /// CHECK:     ldrsb x{{\d+}}, [x{{\d+}}, #8]
  /// CHECK-NOT: sxtb
  public static long $noinline$getByte(ByteHolder o) {
    return o.f;
  }

  /// CHECK-START-ARM64: long Main.$noinline$getShort(Main$ShortHolder) instruction_simplifier_arm64 (after)
  /// CHECK:     Arm64WideningFieldGet
  /// CHECK-NOT: InstanceFieldGet
  /// CHECK-NOT: TypeConversion

  /// CHECK-START-ARM64: long Main.$noinline$getShort(Main$ShortHolder) disassembly (after)
  /// CHECK:     ldrsh x{{\d+}}, [x{{\d+}}, #8]
  /// CHECK-NOT: sxth
  public static long $noinline$getShort(ShortHolder o) {
    return o.f;
  }

  // char zero-extends; there is nothing to merge.

  /// CHECK-START-ARM64: long Main.$noinline$getChar(Main$CharHolder) instruction_simplifier_arm64 (after)
  /// CHECK-NOT: Arm64WideningFieldGet
  public static long $noinline$getChar(CharHolder o) {
    return o.f;
  }

  /// CHECK-START-ARM64: long Main.$noinline$getVolatile(Main$VolHolder) instruction_simplifier_arm64 (after)
  /// CHECK-NOT: Arm64WideningFieldGet
  public static long $noinline$getVolatile(VolHolder o) {
    return o.f;
  }

  /// CHECK-START-ARM64: long Main.$noinline$getStatic() instruction_simplifier_arm64 (after)
  /// CHECK-NOT: Arm64WideningFieldGet
  public static long $noinline$getStatic() {
    return staticInt;
  }

  // The get has a second user that needs the int value, so the 32-bit load
  // must stay.

  /// CHECK-START-ARM64: long Main.$noinline$getUsedTwice(Main$IntHolder) instruction_simplifier_arm64 (after)
  /// CHECK:     InstanceFieldGet
  /// CHECK-NOT: Arm64WideningFieldGet
  public static long $noinline$getUsedTwice(IntHolder o) {
    int v = o.f;
    sink = v;
    return v;
  }

  public static void $noinline$nop() {}

  // The int value is live across a call, so environments reference the get
  // for deoptimization.

  /// CHECK-START-ARM64: long Main.$noinline$getLiveAcrossCall(Main$IntHolder) instruction_simplifier_arm64 (after)
  /// CHECK:     InstanceFieldGet
  /// CHECK-NOT: Arm64WideningFieldGet
  public static long $noinline$getLiveAcrossCall(IntHolder o) {
    int v = o.f;
    $noinline$nop();
    return v;
  }

  static void check(long actual, long expected, String message) {
    if (actual != expected) {
      throw new Error(message + ": expected " + expected + ", got " + actual);
    }
  }

  public static void main(String[] args) {
    IntHolder ih = new IntHolder();
    ih.f = -2;
    check($noinline$getInt(ih), -2L, "getInt");
    ih.f = Integer.MIN_VALUE;
    check($noinline$getInt(ih), -2147483648L, "getInt MIN_VALUE");
    ih.f = Integer.MAX_VALUE;
    check($noinline$getInt(ih), 2147483647L, "getInt MAX_VALUE");

    ByteHolder bh = new ByteHolder();
    bh.f = (byte) -5;
    check($noinline$getByte(bh), -5L, "getByte");
    bh.f = (byte) 0x80;
    check($noinline$getByte(bh), -128L, "getByte MIN_VALUE");

    ShortHolder sh = new ShortHolder();
    sh.f = (short) -300;
    check($noinline$getShort(sh), -300L, "getShort");

    CharHolder ch = new CharHolder();
    ch.f = (char) 0xFFFF;
    check($noinline$getChar(ch), 65535L, "getChar");

    VolHolder vh = new VolHolder();
    vh.f = -7;
    check($noinline$getVolatile(vh), -7L, "getVolatile");

    staticInt = -9;
    check($noinline$getStatic(), -9L, "getStatic");

    ih.f = -11;
    check($noinline$getUsedTwice(ih), -11L, "getUsedTwice");
    check(sink, -11L, "getUsedTwice sink");

    ih.f = -13;
    check($noinline$getLiveAcrossCall(ih), -13L, "getLiveAcrossCall");

    System.out.println("passed");
  }
}
