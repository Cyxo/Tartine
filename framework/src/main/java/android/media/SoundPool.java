package android.media;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import de.jarnbjo.vorbis.VorbisAudioFileReader;
import java.io.ByteArrayInputStream;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.sound.midi.MidiChannel;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequence;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Synthesizer;
import javax.sound.midi.Track;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import tartine.fw.AppFiles;

/**
 * Tartine: short-sound effects through Java Sound. Sampled audio is decoded
 * once into clips. Standard MIDI files are reduced to their first note and
 * played through the host synthesizer, which also covers banks of one-note
 * MIDI samples. Unsupported data loads as a silent entry so the app's
 * playback path continues; a missing audio device never blocks the caller.
 */
public class SoundPool {

    public interface OnLoadCompleteListener {
        void onLoadComplete(SoundPool soundPool, int sampleId, int status);
    }

    private final Map<Integer, Clip> mSounds = new HashMap<>();
    private final Map<Integer, MidiSample> mMidiSounds = new HashMap<>();
    private final Map<Integer, Integer> mStreamToSample = new HashMap<>();
    private final Map<Integer, MidiVoice> mMidiStreams = new HashMap<>();
    private final List<FileInputStream> mDescriptorStreams = new ArrayList<>();
    private final Object mMidiLock = new Object();
    private int mNextSoundId = 1;
    private int mNextStreamId = 1;
    private int mNextMidiChannel;
    private OnLoadCompleteListener mOnLoadCompleteListener;
    private Synthesizer mSynthesizer;
    private MidiChannel[] mMidiChannels;
    private boolean mMidiUnavailable;

    public SoundPool(int maxStreams, int streamType, int srcQuality) {
    }

    public int load(Context context, int resId, int priority) {
        try {
            return load(context.getResources().openRawResource(resId),
                    priority);
        } catch (RuntimeException e) {
            return 0;
        }
    }

    public int load(String path, int priority) {
        try {
            java.nio.file.Path mapped = AppFiles.resolveGuestPath(path);
            return load(new FileInputStream(mapped != null
                    ? mapped.toFile() : new java.io.File(path)), priority);
        } catch (Exception e) {
            return 0;
        }
    }

    public int load(AssetFileDescriptor afd, int priority) {
        if (afd == null) {
            return 0;
        }
        try {
            return load(afd.getFileDescriptor(), afd.getStartOffset(),
                    afd.getLength(), priority);
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /**
     * Reads a bounded descriptor range without consuming or closing the
     * caller's descriptor. Positional channel reads leave its file offset
     * unchanged, which is important when one descriptor supplies many sounds.
     */
    public int load(FileDescriptor fd, long offset, long length, int priority) {
        if (fd == null || offset < 0) {
            return 0;
        }
        try {
            FileInputStream input = new FileInputStream(fd);
            mDescriptorStreams.add(input);
            FileChannel channel = input.getChannel();
            long available = Math.max(0, channel.size() - offset);
            long wanted = length < 0 ? available : Math.min(length, available);
            if (wanted <= 0 || wanted > Integer.MAX_VALUE) {
                return 0;
            }
            ByteBuffer buffer = ByteBuffer.allocate((int) wanted);
            long position = offset;
            while (buffer.hasRemaining()) {
                int count = channel.read(buffer, position);
                if (count < 0) {
                    break;
                }
                position += count;
            }
            byte[] bytes = new byte[buffer.position()];
            buffer.flip();
            buffer.get(bytes);
            return load(new ByteArrayInputStream(bytes), priority);
        } catch (Exception e) {
            return 0;
        }
    }

    private int load(InputStream input, int priority) {
        int id = mNextSoundId++;
        Clip clip = null;
        MidiSample midi = null;
        byte[] bytes;
        try (InputStream source = input) {
            bytes = source.readAllBytes();
        } catch (Exception unsupported) {
            bytes = null;
        }
        if (bytes != null) {
            clip = openClip(bytes);
            if (clip == null) {
                midi = MidiSample.parse(bytes);
            }
        }
        if (clip != null) {
            mSounds.put(id, clip);
        }
        if (midi != null) {
            mMidiSounds.put(id, midi);
        }
        if (mOnLoadCompleteListener != null) {
            mOnLoadCompleteListener.onLoadComplete(this, id,
                    clip == null && midi == null ? -1 : 0);
        }
        return id;
    }

    /**
     * Decodes one sample into a clip. Java Sound covers WAV/AIFF/AU; OGG
     * Vorbis goes through J-Ogg explicitly because its SPI registration is
     * resolved against the caller's context classloader, which is the guest
     * loader here and cannot see the decoder package.
     */
    private static Clip openClip(byte[] bytes) {
        try {
            AudioInputStream audio = AudioSystem.getAudioInputStream(
                    new ByteArrayInputStream(bytes));
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            return clip;
        } catch (Exception unsupported) {
            // Fall through to the Vorbis reader below.
        }
        try {
            AudioInputStream audio = new VorbisAudioFileReader()
                    .getAudioInputStream(new ByteArrayInputStream(bytes));
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            return clip;
        } catch (Exception unsupported) {
            return null;
        }
    }

    public int play(int soundID, float leftVolume, float rightVolume,
            int priority, int loop, float rate) {
        Clip clip = mSounds.get(soundID);
        MidiSample midi = mMidiSounds.get(soundID);
        int stream = mNextStreamId++;
        if (clip == null && midi == null) {
            return 0;
        }
        try {
            float volume = (leftVolume + rightVolume) / 2.0f;
            if (clip != null) {
                clip.stop();
                clip.setFramePosition(0);
                setVolume(clip, volume);
                if (loop != 0) {
                    clip.loop(Clip.LOOP_CONTINUOUSLY);
                } else {
                    clip.start();
                }
            } else {
                playMidi(stream, midi, volume);
            }
            mStreamToSample.put(stream, soundID);
        } catch (RuntimeException e) {
            return 0;
        }
        return stream;
    }

    public void stop(int streamID) {
        Integer sound = mStreamToSample.remove(streamID);
        Clip clip = sound == null ? null : mSounds.get(sound);
        if (clip != null) {
            clip.stop();
        }
        MidiVoice voice = mMidiStreams.remove(streamID);
        if (voice != null) {
            voice.stop();
        }
    }

    public void pause(int streamID) {
        Integer sound = mStreamToSample.get(streamID);
        Clip clip = sound == null ? null : mSounds.get(sound);
        if (clip != null) {
            clip.stop();
        }
        MidiVoice voice = mMidiStreams.get(streamID);
        if (voice != null) {
            voice.stop();
        }
    }

    public void resume(int streamID) {
        Integer sound = mStreamToSample.get(streamID);
        Clip clip = sound == null ? null : mSounds.get(sound);
        if (clip != null) {
            clip.start();
        }
        MidiVoice voice = mMidiStreams.get(streamID);
        if (voice != null) {
            voice.start();
        }
    }

    public void autoPause() {
    }

    public void autoResume() {
    }

    public void setVolume(int streamID, float leftVolume, float rightVolume) {
        Integer sound = mStreamToSample.get(streamID);
        Clip clip = sound == null ? null : mSounds.get(sound);
        float volume = (leftVolume + rightVolume) / 2.0f;
        if (clip != null) {
            setVolume(clip, volume);
        }
        MidiVoice voice = mMidiStreams.get(streamID);
        if (voice != null) {
            voice.setVolume(volume);
        }
    }

    public void setRate(int streamID, float rate) {
    }

    public void setPriority(int streamID, int priority) {
    }

    public void setLoop(int streamID, int loop) {
    }

    public boolean unload(int soundID) {
        Clip clip = mSounds.remove(soundID);
        MidiSample midi = mMidiSounds.remove(soundID);
        if (clip != null) {
            clip.stop();
            clip.close();
        }
        if (midi != null) {
            stopMidiSample(soundID);
        }
        return clip != null || midi != null;
    }

    public void release() {
        for (Clip clip : mSounds.values()) {
            clip.stop();
            clip.close();
        }
        for (MidiVoice voice : mMidiStreams.values()) {
            voice.stop();
        }
        synchronized (mMidiLock) {
            if (mSynthesizer != null) {
                mSynthesizer.close();
                mSynthesizer = null;
                mMidiChannels = null;
            }
        }
        // The streams only borrow the caller's FileDescriptor. Closing one
        // here would also close the caller's stream (and every other range
        // load sharing it), which AOSP SoundPool.release does not do.
        mDescriptorStreams.clear();
        mSounds.clear();
        mMidiSounds.clear();
        mStreamToSample.clear();
        mMidiStreams.clear();
    }

    public void setOnLoadCompleteListener(OnLoadCompleteListener listener) {
        mOnLoadCompleteListener = listener;
    }

    private void playMidi(int stream, MidiSample sample, float volume) {
        MidiChannel[] channels = midiChannels();
        if (channels == null || channels.length == 0) {
            return;
        }
        MidiChannel channel = channels[nextMidiChannel(channels.length)];
        channel.programChange(sample.program);
        MidiVoice voice = new MidiVoice(channel, sample.note,
                sample.velocity, volume);
        mMidiStreams.put(stream, voice);
        voice.start();
    }

    private int nextMidiChannel(int count) {
        int channel = mNextMidiChannel % count;
        mNextMidiChannel = (channel + 1) % count;
        if (channel == 9) {
            // General MIDI channel 10 is percussion, not a melodic instrument.
            channel = (channel + 1) % count;
            mNextMidiChannel = (channel + 1) % count;
        }
        return channel;
    }

    private MidiChannel[] midiChannels() {
        synchronized (mMidiLock) {
            if (mMidiChannels != null) {
                return mMidiChannels;
            }
            if (mMidiUnavailable) {
                return null;
            }
            try {
                mSynthesizer = MidiSystem.getSynthesizer();
                mSynthesizer.open();
                mMidiChannels = mSynthesizer.getChannels();
            } catch (Exception unavailable) {
                mMidiUnavailable = true;
                mSynthesizer = null;
                mMidiChannels = null;
            }
            return mMidiChannels;
        }
    }

    private void stopMidiSample(int soundID) {
        List<Integer> streams = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : mStreamToSample.entrySet()) {
            if (entry.getValue() == soundID) {
                streams.add(entry.getKey());
            }
        }
        for (Integer stream : streams) {
            stop(stream);
        }
    }

    private static void setVolume(Clip clip, float volume) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gain = (FloatControl) clip.getControl(
                FloatControl.Type.MASTER_GAIN);
        float clamped = Math.max(0.0f, Math.min(1.0f, volume));
        float db = clamped <= 0.0001f ? -80.0f
                : (float) (20.0 * Math.log10(clamped));
        gain.setValue(Math.max(gain.getMinimum(),
                Math.min(gain.getMaximum(), db)));
    }

    /** The melodic event carried by a one-note Standard MIDI File. */
    private static final class MidiSample {
        private final int program;
        private final int note;
        private final int velocity;

        MidiSample(int program, int note, int velocity) {
            this.program = program;
            this.note = note;
            this.velocity = velocity;
        }

        static MidiSample parse(byte[] bytes) {
            try {
                Sequence sequence = MidiSystem.getSequence(
                        new ByteArrayInputStream(bytes));
                int[] programs = new int[16];
                for (Track track : sequence.getTracks()) {
                    for (int i = 0; i < track.size(); i++) {
                        MidiEvent event = track.get(i);
                        MidiMessage message = event.getMessage();
                        if (!(message instanceof ShortMessage shortMessage)) {
                            continue;
                        }
                        int channel = shortMessage.getChannel();
                        if (shortMessage.getCommand()
                                == ShortMessage.PROGRAM_CHANGE) {
                            programs[channel] = shortMessage.getData1();
                        } else if (shortMessage.getCommand()
                                == ShortMessage.NOTE_ON
                                && shortMessage.getData2() > 0) {
                            return new MidiSample(programs[channel],
                                    shortMessage.getData1(),
                                    shortMessage.getData2());
                        }
                    }
                }
            } catch (Exception unsupported) {
                return null;
            }
            return null;
        }
    }

    /** One synthesizer voice, independently stoppable and adjustable. */
    private static final class MidiVoice {
        private final MidiChannel channel;
        private final int note;
        private final int velocity;
        private float volume;

        MidiVoice(MidiChannel channel, int note, int velocity, float volume) {
            this.channel = channel;
            this.note = note;
            this.velocity = velocity;
            setVolume(volume);
        }

        void start() {
            channel.noteOn(note, Math.max(1, Math.min(127,
                    Math.round(velocity * clamp(volume)))));
        }

        void stop() {
            channel.noteOff(note);
        }

        void setVolume(float volume) {
            this.volume = clamp(volume);
            channel.controlChange(7, Math.round(this.volume * 127));
        }

        private static float clamp(float value) {
            return Math.max(0.0f, Math.min(1.0f, value));
        }
    }
}
