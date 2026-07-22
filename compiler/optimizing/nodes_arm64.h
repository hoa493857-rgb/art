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

// A get of a non-volatile int8/int16/int32 instance field whose value is
// widened to int64, emitted as a single sign-extending load (LDRSB/LDRSH/
// LDRSW into an X register). Created by the arm64 instruction simplifier
// from an HInstanceFieldGet whose only use is an int64 HTypeConversion; the
// sign-extension is computed at the position of the load, which is correct
// because it is a pure function of the loaded value. The node type is
// kInt64 while GetFieldType() keeps the field's storage type.
class HArm64WideningFieldGet final : public HExpression<1, HFieldAccess> {
 public:
  HArm64WideningFieldGet(HInstruction* object, const FieldInfo& field_info, uint32_t dex_pc)
      : HExpression(kArm64WideningFieldGet,
                    SideEffects::FieldReadOfType(field_info.GetFieldType(),
                                                 /* is_volatile= */ false),
                    field_info.GetField(),
                    field_info.GetFieldType(),
                    field_info.GetFieldOffset(),
                    /* is_volatile= */ false,
                    field_info.GetFieldIndex(),
                    field_info.GetDeclaringClassDefIndex(),
                    field_info.GetDexFile(),
                    dex_pc) {
    DCHECK(!field_info.IsVolatile());
    DCHECK(field_info.GetFieldType() == DataType::Type::kInt8 ||
           field_info.GetFieldType() == DataType::Type::kInt16 ||
           field_info.GetFieldType() == DataType::Type::kInt32);
    SetPackedField<TypeField>(DataType::Type::kInt64);
    SetRawInputAt(0, object);
  }

  bool IsClonable() const override { return true; }
  bool CanBeMoved() const override { return true; }

  bool InstructionDataEquals(const HInstruction* other) const override {
    const HArm64WideningFieldGet* other_get = other->AsArm64WideningFieldGet();
    return GetFieldOffset().SizeValue() == other_get->GetFieldOffset().SizeValue();
  }

  size_t ComputeHashCode() const override {
    return (HInstruction::ComputeHashCode() << 7) | GetFieldOffset().SizeValue();
  }

  bool CanDoImplicitNullCheckOn(HInstruction* obj) const override {
    return (obj == InputAt(0)) && art::CanDoImplicitNullCheckOn(GetFieldOffset().Uint32Value());
  }

  DECLARE_INSTRUCTION(Arm64WideningFieldGet);

 protected:
  DEFAULT_COPY_CONSTRUCTOR(Arm64WideningFieldGet);
};

}  // namespace art

#endif  // ART_COMPILER_OPTIMIZING_NODES_ARM64_H_
