package de.jakob.lotm.story.condition;

import de.jakob.lotm.story.engine.StoryContext;

@FunctionalInterface
public interface StoryCondition {

    StoryCondition ALWAYS = ctx -> true;

    boolean test(StoryContext ctx);
}
