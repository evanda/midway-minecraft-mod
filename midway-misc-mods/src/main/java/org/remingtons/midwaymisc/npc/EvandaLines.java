package org.remingtons.midwaymisc.npc;

import java.util.List;
import net.minecraft.util.RandomSource;

/**
 * What Evanda says when you talk to him: a proverb (King James Version), a line of Tennyson or Poe, or an insult from
 * Shakespeare. All of them are long out of copyright.
 */
public final class EvandaLines {
	private EvandaLines() {
	}

	public record Line(String text, String source) {
	}

	public static final List<Line> PROVERBS = List.of(
			new Line("A soft answer turneth away wrath: but grievous words stir up anger.", "Proverbs 15:1"),
			new Line("Iron sharpeneth iron; so a man sharpeneth the countenance of his friend.", "Proverbs 27:17"),
			new Line("Go to the ant, thou sluggard; consider her ways, and be wise.", "Proverbs 6:6"),
			new Line("A merry heart doeth good like a medicine: but a broken spirit drieth the bones.", "Proverbs 17:22"),
			new Line("Trust in the LORD with all thine heart; and lean not unto thine own understanding.", "Proverbs 3:5"),
			new Line("Pride goeth before destruction, and an haughty spirit before a fall.", "Proverbs 16:18"),
			new Line("A word fitly spoken is like apples of gold in pictures of silver.", "Proverbs 25:11"),
			new Line("He that walketh with wise men shall be wise: but a companion of fools shall be destroyed.", "Proverbs 13:20"),
			new Line("A friend loveth at all times, and a brother is born for adversity.", "Proverbs 17:17"),
			new Line("As cold waters to a thirsty soul, so is good news from a far country.", "Proverbs 25:25"),
			new Line("Commit thy works unto the LORD, and thy thoughts shall be established.", "Proverbs 16:3"));

	public static final List<Line> POETS = List.of(
			new Line("'Tis better to have loved and lost than never to have loved at all.", "Tennyson, In Memoriam A.H.H."),
			new Line("To strive, to seek, to find, and not to yield.", "Tennyson, Ulysses"),
			new Line("I am a part of all that I have met.", "Tennyson, Ulysses"),
			new Line("Tho' much is taken, much abides.", "Tennyson, Ulysses"),
			new Line("Knowledge comes, but wisdom lingers.", "Tennyson, Locksley Hall"),
			new Line("Ring out the old, ring in the new.", "Tennyson, In Memoriam A.H.H."),
			new Line("Quoth the Raven, \"Nevermore.\"", "Poe, The Raven"),
			new Line("All that we see or seem is but a dream within a dream.", "Poe, A Dream Within a Dream"),
			new Line("Once upon a midnight dreary, while I pondered, weak and weary...", "Poe, The Raven"),
			new Line("Deep into that darkness peering, long I stood there wondering, fearing.", "Poe, The Raven"));

	public static final List<Line> INSULTS = List.of(
			new Line("Thou art as fat as butter.", "Shakespeare, Henry IV, Part 1"),
			new Line("Away, you starvelling, you elf-skin, you dried neat's-tongue!", "Shakespeare, Henry IV, Part 1"),
			new Line("Away, you mouldy rogue, away!", "Shakespeare, Henry IV, Part 2"),
			new Line("I do desire we may be better strangers.", "Shakespeare, As You Like It"),
			new Line("More of your conversation would infect my brain.", "Shakespeare, Coriolanus"),
			new Line("Thou cream-faced loon!", "Shakespeare, Macbeth"),
			new Line("Out, dunghill!", "Shakespeare, King John"),
			new Line("You are not worth the dust which the rude wind blows in your face.", "Shakespeare, King Lear"),
			new Line("I'll beat thee, but I should infect my hands.", "Shakespeare, Timon of Athens"),
			new Line("Methinks thou art a general offence, and every man should beat thee.", "Shakespeare, All's Well That Ends Well"));

	/** One line, the three kinds equally likely. */
	public static Line pick(RandomSource random) {
		List<Line> pool = switch (random.nextInt(3)) {
			case 0 -> PROVERBS;
			case 1 -> POETS;
			default -> INSULTS;
		};
		return pool.get(random.nextInt(pool.size()));
	}
}
