# ProbeJS Legacy 6.3.5 -> 6.4.0

This version greatly improves Typescript conformance of generated type declarations. On a bare-bone 1.16.5 environment, running `npx --yes --package typescript@7.1.2 tsc --skipLibCheck false` on generated declarations across all 3 script types reports 46% less error.

- Fix generic type variables missing from lambda types built through `JSLambdaType.Builder`
- Same-name methods are now filtered in a batch, providing much better method overload resolution
- Fix missing imports for input/convertible types (`$X_`) used by accessors generated from fields
- Exclude synthetic fields, constructors and methods from member collection, preventing references to nonexistent anonymous-class types such as `$X$1_`
- Methods that explicitly override `Object` methods (`equals`, `hashCode`, `toString`) will now be kept
- Fields of JS primitive types are kept as plain properties, to make generated declarations look cleaner
- Fix abstract class not formatted as abstract
- A class can now still be available when reading its members fails
  - E.g. `Error when trying to add 'class net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket$AttributeSnapshot' into class registry`
