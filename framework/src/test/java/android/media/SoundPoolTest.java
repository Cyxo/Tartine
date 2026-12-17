package android.media;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequence;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Track;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** MIDI decoding and descriptor-range ownership in SoundPool. */
class SoundPoolTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void midiSampleLoadsPlaysAndStops() throws Exception {
        Path midi = temporaryDirectory.resolve("note.mid");
        Files.write(midi, midiBytes(60));
        SoundPool pool = new SoundPool(4, 3, 0);
        try {
            int sound = pool.load(midi.toString(), 1);
            assertTrue(sound > 0);
            int stream = pool.play(sound, 1.0f, 1.0f, 1, 0, 1.0f);
            assertTrue(stream > 0);
            pool.setVolume(stream, 0.5f, 0.5f);
            pool.pause(stream);
            pool.resume(stream);
            pool.stop(stream);
            assertTrue(pool.unload(sound));
        } finally {
            pool.release();
        }
    }

    @Test
    void descriptorRangesDoNotConsumeOrCloseTheCaller() throws Exception {
        byte[] first = midiBytes(60);
        byte[] second = midiBytes(64);
        ByteArrayOutputStream joined = new ByteArrayOutputStream();
        joined.write(first);
        joined.write(second);
        File file = temporaryDirectory.resolve("bank.mid").toFile();
        Files.write(file.toPath(), joined.toByteArray());
        SoundPool pool = new SoundPool(4, 3, 0);
        try (FileInputStream input = new FileInputStream(file)) {
            int firstSound = pool.load(input.getFD(), 0, first.length, 1);
            int secondSound = pool.load(input.getFD(), first.length,
                    second.length, 1);

            assertTrue(firstSound > 0);
            assertTrue(secondSound > 0);
            assertNotEquals(firstSound, secondSound);
            assertEquals('M', input.read(),
                    "positional range reads leave the caller's offset intact");
            int stream = pool.play(secondSound, 1.0f, 1.0f, 1, 0, 1.0f);
            assertTrue(stream > 0);
            pool.stop(stream);
        } finally {
            pool.release();
        }
    }

    @Test
    void oggVorbisDecodesToPcmThroughJavaSound() throws Exception {
        try (InputStream source = getClass().getResourceAsStream(
                "/tartine/test-tone.ogg");
                AudioInputStream audio = AudioSystem.getAudioInputStream(
                        source)) {
            assertEquals(22050.0f, audio.getFormat().getSampleRate());
            assertEquals(1, audio.getFormat().getChannels());
            assertEquals(16, audio.getFormat().getSampleSizeInBits());
            byte[] pcm = audio.readAllBytes();
            assertTrue(pcm.length > 1000,
                    "the Vorbis stream decodes to real PCM frames");
        }
    }

    @Test
    void oggSampleLoadsAndPlays() throws Exception {
        Path ogg = temporaryDirectory.resolve("tone.ogg");
        try (InputStream source = getClass().getResourceAsStream(
                "/tartine/test-tone.ogg")) {
            Files.copy(source, ogg, StandardCopyOption.REPLACE_EXISTING);
        }
        SoundPool pool = new SoundPool(4, 3, 0);
        try {
            int sound = pool.load(ogg.toString(), 1);
            assertTrue(sound > 0);
            int stream = pool.play(sound, 1.0f, 1.0f, 1, 0, 1.0f);
            assertTrue(stream > 0, "a decoded OGG clip plays");
            pool.stop(stream);
            assertTrue(pool.unload(sound));
        } finally {
            pool.release();
        }
    }

    private static byte[] midiBytes(int note) throws Exception {
        Sequence sequence = new Sequence(Sequence.PPQ, 480);
        Track track = sequence.createTrack();
        ShortMessage program = new ShortMessage();
        program.setMessage(ShortMessage.PROGRAM_CHANGE, 0, 0, 0);
        track.add(new MidiEvent(program, 0));
        ShortMessage on = new ShortMessage();
        on.setMessage(ShortMessage.NOTE_ON, 0, note, 100);
        track.add(new MidiEvent(on, 0));
        ShortMessage off = new ShortMessage();
        off.setMessage(ShortMessage.NOTE_OFF, 0, note, 0);
        track.add(new MidiEvent(off, 480));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        MidiSystem.write(sequence, 1, bytes);
        return bytes.toByteArray();
    }
}
