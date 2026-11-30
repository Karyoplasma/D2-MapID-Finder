package core;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public final class SaveHeaderReader {
	private static final int VERSION_OFFSET = 4;
	private static final int LEGACY_VERSION_THRESHOLD = 105;
	private static final int NAME_LENGTH = 16;
	private static final int FILE_SIGNATURE = 0xAA55AA55;

	private static final String[] CHARACTER_CLASSES = { "Amazon", "Sorceress", "Necromancer", "Paladin", "Barbarian",
			"Druid", "Assassin", "Warlock" };
	private static final String[] DIFFICULTIES = { "Normal", "Nightmare", "Hell" };
	// nameOffset, classOffset, levelOffset, difficultyOffset, mapIdOffset
	private static final DataOffsets LEGACY_OFFSETS = new DataOffsets(0x14, 0x28, 0x2B, 0xA8, 0xAB);
	private static final DataOffsets MODERN_OFFSETS = new DataOffsets(0x12B, 0x18, 0x1B, 0xA8, 0xAB);

	public static final class HeaderInfo {
		public final String charName;
		public final int charLevel;
		public final String charClass;
		public final String difficulty;
		public final int mapSeed;

		private HeaderInfo(String charName, int charLevel, String charClass, String difficulty, int mapSeed) {
			this.charName = charName;
			this.charLevel = charLevel;
			this.charClass = charClass;
			this.difficulty = difficulty;
			this.mapSeed = mapSeed;
		}
	}

	private static final class DataOffsets {
		private final int nameOffset;
		private final int classOffset;
		private final int levelOffset;
		private final int difficultyOffset;
		private final int mapIdOffset;
		private final int bytesToRead;

		private DataOffsets(int nameOffset, int classOffset, int levelOffset, int difficultyOffset, int mapIdOffset) {
			this.nameOffset = nameOffset;
			this.classOffset = classOffset;
			this.levelOffset = levelOffset;
			this.difficultyOffset = difficultyOffset;
			this.mapIdOffset = mapIdOffset;
			this.bytesToRead = calculateBytesToRead();
		}

		private int calculateBytesToRead() {
			int nameEnd = nameOffset + NAME_LENGTH;
			int classEnd = classOffset + Byte.BYTES;
			int levelEnd = levelOffset + Byte.BYTES;
			int diffEnd = difficultyOffset + DIFFICULTIES.length;
			int mapEnd = mapIdOffset + Integer.BYTES;

			return Math.max(Math.max(nameEnd, Math.max(classEnd, levelEnd)), Math.max(diffEnd, mapEnd));
		}
	}

	private SaveHeaderReader() {
	}

	public static HeaderInfo read(File charFile) throws IOException {
		try (RandomAccessFile raf = new RandomAccessFile(charFile, "r")) {
			long fileLength = raf.length();
			if (fileLength < VERSION_OFFSET + Integer.BYTES) {
				throw new IOException("Save file header is too short to read version.");
			}

			byte[] checkBytes = new byte[Integer.BYTES];
			raf.seek(0);
			raf.readFully(checkBytes);

			int signature = ByteBuffer.wrap(checkBytes).order(ByteOrder.LITTLE_ENDIAN).getInt();

			if (signature != FILE_SIGNATURE) {
				throw new IOException("Selected file is not a Diablo save file!");
			}

			raf.seek(VERSION_OFFSET);
			raf.readFully(checkBytes);
			int version = ByteBuffer.wrap(checkBytes).order(ByteOrder.LITTLE_ENDIAN).getInt();
			DataOffsets offsets = (version < LEGACY_VERSION_THRESHOLD) ? LEGACY_OFFSETS : MODERN_OFFSETS;

			if (fileLength < offsets.bytesToRead) {
				throw new IOException("Save file header is incomplete.");
			}

			byte[] bytes = new byte[offsets.bytesToRead];
			raf.seek(0);
			raf.readFully(bytes);
			ByteBuffer buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);

			String charName = readName(buf, offsets);
			int charLvl = Byte.toUnsignedInt(buf.get(offsets.levelOffset));
			String charClass = readClass(buf, offsets);
			String charDiff = readDifficulty(buf, offsets);
			int mapSeed = buf.getInt(offsets.mapIdOffset);

			return new HeaderInfo(charName, charLvl, charClass, charDiff, mapSeed);
		}
	}

	private static String readName(ByteBuffer buf, DataOffsets offsets) {
		byte[] nameBytes = new byte[NAME_LENGTH];
		buf.position(offsets.nameOffset);
		buf.get(nameBytes);
		return new String(nameBytes, StandardCharsets.UTF_8).trim();
	}

	private static String readClass(ByteBuffer buf, DataOffsets offsets) {
		int classId = Byte.toUnsignedInt(buf.get(offsets.classOffset));
		return (classId < CHARACTER_CLASSES.length) ? CHARACTER_CLASSES[classId] : "Undefined";
	}

	private static String readDifficulty(ByteBuffer buf, DataOffsets offsets) {
		for (int i = 0; i < DIFFICULTIES.length; i++) {
			if (buf.get(offsets.difficultyOffset + i) != 0) {
				return DIFFICULTIES[i];
			}
		}
		return "Undefined";
	}
}
