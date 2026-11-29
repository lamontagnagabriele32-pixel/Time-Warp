package com.timewarp.timewarp.item;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;

public class ScarletBladeItem extends SwordItem {

    public ScarletBladeItem(Tier tier, Properties properties) {
        super(tier, 3, -2.4F, properties);
    }

    // Impedisce che l'item despawni mai modificando la sua durata massima
    @Override
    public int getEntityLifespan(ItemStack itemStack, Level level) {
        return Integer.MAX_VALUE; // Non despawna mai
    }

    // Fix principale per manipolare l'entità a terra ogni tick
    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity != null) {
            // SOLUZIONE: Nei mapping 1.20.1 Forge espone una variabile pubblica chiamata 'lifespan'.
            // Invece di diminuire l'età (che è privata), aumentiamo il tempo che gli resta da vivere.
            // Poiché hai già messo Integer.MAX_VALUE sopra, l'item non despawnerà,
            // ma se vuoi resettare comunque i counter interni per scopi di sincronizzazione o logica di rewind:

            if (entity.lifespan < Integer.MAX_VALUE - 100) {
                entity.lifespan += 10;
            }

            // NOTA: Se l'intento è fare in modo che non possa essere raccolto subito o resettare il pickup delay:
            // entity.setPickUpDelay(Math.max(entity.getPickUpDelay() - 1, 0));
        }
        return false;
    }
}