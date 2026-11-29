import Lake
open Lake DSL

package «hsb-formal» where
  leanOptions := #[
    ⟨`autoImplicit, false⟩
  ]

@[default_target]
lean_lib «HSB» where
