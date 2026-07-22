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

  // On ARM64, `((long) intValue) & mask` with every mask bit at and above
  // bit 32 clear folds into one Arm64MaskedIntToLong, emitted as a single
  // AND reading the 64-bit view of the value's W register: the mask makes
  // the conversion's sign-extension unobservable. A mask with bit 32 set
  // and a long value without a conversion must not fold, and a conversion
  // with a second user must survive.

  /// CHECK-START-ARM64: long Main.$noinline$toUnsignedLong(int) instruction_simplifier_arm64 (after)
  /// CHECK:     Arm64MaskedIntToLong
  /// CHECK-NOT: TypeConversion

  /// CHECK-START-ARM64: long Main.$noinline$toUnsignedLong(int) disassembly (after)
  /// CHECK:     and x{{\d+}}, x{{\d+}}, #0xffffffff
  /// CHECK-NOT: sxtw
  public static long $noinline$toUnsignedLong(int i) {
    return i & 0xFFFFFFFFL;
  }

  /// CHECK-START-ARM64: long Main.$noinline$maskPattern(int) instruction_simplifier_arm64 (after)
  /// CHECK:     Arm64MaskedIntToLong
  /// CHECK-NOT: TypeConversion

  // 0xff00ff00 is not a 64-bit logical immediate (the pattern would have
  // to repeat across all 64 bits), but the W-form AND takes it and clears
  // the upper half of the register.

  /// CHECK-START-ARM64: long Main.$noinline$maskPattern(int) disassembly (after)
  /// CHECK:     and w{{\d+}}, w{{\d+}}, #0xff00ff00
  /// CHECK-NOT: sxtw
  public static long $noinline$maskPattern(int i) {
    return i & 0xFF00FF00L;
  }

  // Bit 32 of the mask is set, so the sign-extension is observable.

  /// CHECK-START-ARM64: long Main.$noinline$maskBit32(int) instruction_simplifier_arm64 (after)
  /// CHECK-NOT: Arm64MaskedIntToLong

  /// CHECK-START-ARM64: long Main.$noinline$maskBit32(int) disassembly (after)
  /// CHECK: sxtw
  public static long $noinline$maskBit32(int i) {
    return i & 0x1FFFFFFFFL;
  }

  // No conversion: the value is already long.

  /// CHECK-START-ARM64: long Main.$noinline$maskLong(long) instruction_simplifier_arm64 (after)
  /// CHECK-NOT: Arm64MaskedIntToLong
  public static long $noinline$maskLong(long l) {
    return l & 0xFFFFFFFFL;
  }

  // The conversion has a second user, so the SXTW survives next to the
  // folded AND.

  /// CHECK-START-ARM64: long Main.$noinline$maskAndAdd(int) instruction_simplifier_arm64 (after)
  /// CHECK-DAG: TypeConversion
  /// CHECK-DAG: Arm64MaskedIntToLong

  /// CHECK-START-ARM64: long Main.$noinline$maskAndAdd(int) disassembly (after)
  /// CHECK-DAG: sxtw
  /// CHECK-DAG: and x{{\d+}}, x{{\d+}}, #0xffffffff
  public static long $noinline$maskAndAdd(int i) {
    long l = i;
    return (l & 0xFFFFFFFFL) + l;
  }

  static void check(long actual, long expected, String message) {
    if (actual != expected) {
      throw new Error(message + ": expected " + expected + ", got " + actual);
    }
  }

  public static void main(String[] args) {
    check($noinline$toUnsignedLong(-1), 4294967295L, "toUnsignedLong(-1)");
    check($noinline$toUnsignedLong(Integer.MIN_VALUE), 2147483648L, "toUnsignedLong(MIN_VALUE)");
    check($noinline$toUnsignedLong(7), 7L, "toUnsignedLong(7)");
    check(Integer.toUnsignedLong(-2), $noinline$toUnsignedLong(-2), "Integer.toUnsignedLong");

    check($noinline$maskPattern(-1), 0xFF00FF00L, "maskPattern(-1)");
    check($noinline$maskPattern(0x12345678), 0x12005600L, "maskPattern(0x12345678)");

    check($noinline$maskBit32(-1), 0x1FFFFFFFFL, "maskBit32(-1)");
    check($noinline$maskBit32(5), 5L, "maskBit32(5)");

    check($noinline$maskLong(-1L), 4294967295L, "maskLong(-1)");
    check($noinline$maskLong(0x123456789AL), 0x3456789AL, "maskLong");

    check($noinline$maskAndAdd(-1), 4294967294L, "maskAndAdd(-1)");
    check($noinline$maskAndAdd(3), 6L, "maskAndAdd(3)");

    System.out.println("passed");
  }
}
