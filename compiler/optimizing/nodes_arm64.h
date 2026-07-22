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

// Two stores to neighbouring non-volatile primitive instance fields of the
// same object, emitted as a single STP. Created by the arm64 instruction
// simplifier from two directly consecutive HInstanceFieldSets (nothing may
// be scheduled between them, so merging them cannot reorder the stores
// relative to any other instruction). Input 1 holds the value stored at the
// lower field offset, input 2 the value at `GetLowOffset() + size`. Both
// fields have the same size (4 or 8 bytes) and register bank; references
// are excluded so no write barriers or heap poisoning are involved.
class HArm64FieldSetPair final : public HExpression<3> {
 public:
  HArm64FieldSetPair(HInstruction* object,
                     HInstruction* low_value,
                     HInstruction* high_value,
                     DataType::Type low_type,
                     DataType::Type high_type,
                     uint32_t low_offset,
                     uint32_t dex_pc = kNoDexPc)
      : HExpression(kArm64FieldSetPair,
                    SideEffects::FieldWriteOfType(low_type, /* is_volatile= */ false)
                        .Union(SideEffects::FieldWriteOfType(high_type,
                                                             /* is_volatile= */ false)),
                    dex_pc),
        low_type_(low_type),
        high_type_(high_type),
        low_offset_(low_offset) {
    DCHECK_EQ(DataType::Size(low_type), DataType::Size(high_type));
    DCHECK_NE(low_type, DataType::Type::kReference);
    DCHECK_NE(high_type, DataType::Type::kReference);
    SetRawInputAt(0, object);
    SetRawInputAt(1, low_value);
    SetRawInputAt(2, high_value);
  }

  bool IsClonable() const override { return true; }

  bool CanDoImplicitNullCheckOn(HInstruction* obj) const override {
    return (obj == InputAt(0)) && art::CanDoImplicitNullCheckOn(low_offset_);
  }

  DataType::Type GetLowType() const { return low_type_; }
  DataType::Type GetHighType() const { return high_type_; }
  uint32_t GetLowOffset() const { return low_offset_; }
  size_t GetSlotSize() const { return DataType::Size(low_type_); }

  DECLARE_INSTRUCTION(Arm64FieldSetPair);

 protected:
  DEFAULT_COPY_CONSTRUCTOR(Arm64FieldSetPair);

 private:
  const DataType::Type low_type_;
  const DataType::Type high_type_;
  const uint32_t low_offset_;
};

}  // namespace art

#endif  // ART_COMPILER_OPTIMIZING_NODES_ARM64_H_
