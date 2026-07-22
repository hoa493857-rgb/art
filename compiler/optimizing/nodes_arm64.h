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

#ifndef ART_COMPILER_OPTIMIZING_NODES_ARM64_H_
#define ART_COMPILER_OPTIMIZING_NODES_ARM64_H_

#include "data_type.h"

namespace art HIDDEN {

// The value of `((long) value) & mask` where `value` is a 32-bit or
// narrower integral value and every mask bit at and above bit 32 is clear.
// The mask makes the conversion's sign-extension unobservable, so no
// separate extension instruction is needed: the node is emitted as a
// single AND reading the 64-bit view of the value's W register, and the
// mask clears the register's undefined upper half together with the sign
// bits. Created by the arm64 instruction simplifier from an int64 HAnd of
// an int-to-long HTypeConversion and such a constant.
class HArm64MaskedIntToLong final : public HExpression<2> {
 public:
  HArm64MaskedIntToLong(HInstruction* value, HConstant* mask, uint32_t dex_pc)
      : HExpression(kArm64MaskedIntToLong,
                    DataType::Type::kInt64,
                    SideEffects::None(),
                    dex_pc) {
    DCHECK(mask->IsLongConstant());
    SetRawInputAt(0, value);
    SetRawInputAt(1, mask);
  }

  bool IsClonable() const override { return true; }
  bool CanBeMoved() const override { return true; }

  bool InstructionDataEquals([[maybe_unused]] const HInstruction* other) const override {
    return true;
  }

  DECLARE_INSTRUCTION(Arm64MaskedIntToLong);

 protected:
  DEFAULT_COPY_CONSTRUCTOR(Arm64MaskedIntToLong);
};

}  // namespace art

#endif  // ART_COMPILER_OPTIMIZING_NODES_ARM64_H_
