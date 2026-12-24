# ProbeJS Legacy 6.3.4 -> 6.3.5

- Support for non-static inner class referencing type params from outer class

# ProbeJS Legacy 6.3.3 -> 6.3.4

- Fix crash at startup
- Fix classes modified by one dump disappeared from other non-modifying dumps

# ProbeJS Legacy 6.3.2 -> 6.3.3

- Fixed convertible types (`$XXX_`, the widened type used for method/constructor parameters) missing on files that were requested by plugins other than the one assigning the type. Parameter types are no longer randomly missing or narrowed to the plain class type
- [1.16.5] Fixed KubeJS recipe doc ignoring the recipe class, so return type of `event.recipes.kubejs.shaped()` / `.shapeless()` works properly
- [1.16.5] Added builtin data for the `recipes` event, so `onEvent('recipes', ...)` now provides the correct event type
- Fixed `[Symbol.iterator]()` return type: an overloaded `iterator(...)` with parameters is no longer mistaken for the iterator of `Iterable<T>`
- Fixed `Clazz#getFunctionalMethod()` giving wrong result under concurrent access, which could make a functional interface be treated as a normal one, and its lambda-widened type randomly missing
