package zzzank.probejs.mixins;

import dev.latvian.kubejs.item.custom.ItemType;
import dev.latvian.kubejs.item.custom.ItemTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/**
 * @author ZZZank
 */
@Mixin(value = ItemTypes.class, remap = false)
public interface AccessItemTypes {

    @Accessor
    static Map<String, ItemType> getMAP() {
        // fallback in test environment
        return Map.of();
    }
}
