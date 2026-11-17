package de.jakob.lotm.story.action;

import de.jakob.lotm.story.engine.StoryContext;

import java.util.List;

@FunctionalInterface
public interface StoryAction {

    void run(StoryContext ctx);

    static void runAll(List<StoryAction> actions, StoryContext ctx) {
        for (StoryAction action : actions) action.run(ctx);
    }
}
