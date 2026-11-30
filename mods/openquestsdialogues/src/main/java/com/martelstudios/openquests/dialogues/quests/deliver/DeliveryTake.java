package com.martelstudios.openquests.dialogues.quests.deliver;

import javax.annotation.Nonnull;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Works out what a delivery takes from an inventory, kept apart from the inventory itself so the
 * counting can be checked without a server.
 */
public final class DeliveryTake {

    private DeliveryTake() {}

    /**
     * @param removals how many to take from each slot.
     * @param perItem  how many each requested item receives.
     */
    public record Taken(@Nonnull int[] removals, @Nonnull int[] perItem) {}

    /**
     * Takes for each item in order, slot by slot, at most what it still misses, so two items
     * accepting the same stack never count it twice.
     *
     * @param slotIds the item in each slot, {@code null} when empty.
     */
    @Nonnull
    public static Taken take(@Nonnull String[] slotIds, @Nonnull int[] slotQuantities, @Nonnull List<Predicate<String>> items, @Nonnull int[] missing) {
        int[] left = slotQuantities.clone();
        int[] removals = new int[slotIds.length];
        int[] perItem = new int[items.size()];
        // shortcut: greedy in item order, so overlapping filters can miss a valid split; match items to slots if authors overlap them.
        for (int item = 0; item < items.size(); item++) {
            int needed = missing[item];
            for (int slot = 0; slot < slotIds.length && needed > 0; slot++) {
                if (left[slot] <= 0 || slotIds[slot] == null || !items.get(item).test(slotIds[slot])) continue;
                int taken = Math.min(left[slot], needed);
                left[slot] -= taken;
                removals[slot] += taken;
                perItem[item] += taken;
                needed -= taken;
            }
        }
        return new Taken(removals, perItem);
    }

    /**
     * @return for each item id carried, in slot order, how many one delivery of everything takes,
     * which is what a whole-only screen lists; ids giving nothing are left out.
     */
    @Nonnull
    public static Map<String, Integer> givenAll(@Nonnull String[] slotIds, @Nonnull int[] slotQuantities, @Nonnull List<Predicate<String>> items, @Nonnull int[] missing) {
        int[] removals = take(slotIds, slotQuantities, items, missing).removals();
        Map<String, Integer> given = new LinkedHashMap<>();
        for (int slot = 0; slot < slotIds.length; slot++) {
            if (removals[slot] > 0) given.merge(slotIds[slot], removals[slot], Integer::sum);
        }
        return given;
    }

    /**
     * @param perItem a plan's {@link Taken#perItem()}, so a stack matching two items is not counted for both.
     * @return whether something is missing and the plan covers all of it, which a whole-only delivery needs.
     */
    public static boolean whole(@Nonnull int[] perItem, @Nonnull int[] missing) {
        boolean any = false;
        for (int item = 0; item < missing.length; item++) {
            if (perItem[item] < missing[item]) return false;
            any |= missing[item] > 0;
        }
        return any;
    }

    /**
     * @return for each item id carried, in slot order, how many handing over that item alone would
     * take, which is what its button gives; ids giving nothing are left out.
     */
    @Nonnull
    public static Map<String, Integer> givable(@Nonnull String[] slotIds, @Nonnull int[] slotQuantities, @Nonnull List<Predicate<String>> items, @Nonnull int[] missing) {
        Map<String, Integer> givable = new LinkedHashMap<>();
        for (String id : slotIds) {
            if (id == null || givable.containsKey(id)) continue;
            int total = 0;
            for (int removal : take(only(slotIds, id), slotQuantities, items, missing).removals()) total += removal;
            givable.put(id, total);
        }
        givable.values().removeIf(total -> total == 0);
        return givable;
    }

    /**
     * @return the slots with every item but one emptied, so a take hands over that item alone.
     */
    @Nonnull
    public static String[] only(@Nonnull String[] slotIds, @Nonnull String itemId) {
        String[] only = new String[slotIds.length];
        for (int slot = 0; slot < slotIds.length; slot++) {
            if (itemId.equals(slotIds[slot])) only[slot] = itemId;
        }
        return only;
    }
}
