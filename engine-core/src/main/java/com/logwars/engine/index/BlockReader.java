package com.logwars.engine.index;

import com.logwars.engine.codec.VarInt;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public class BlockReader implements AutoCloseable {

    private final BlockMetadata metadata;
    private final FileChannel tsChannel;
    private final FileChannel userChannel;
    private final FileChannel actionChannel;

    public BlockReader(Path blockPath, BlockMetadata metadata) throws IOException {
        this.metadata = metadata;
        this.tsChannel = FileChannel.open(blockPath.resolve("ts.bin"), StandardOpenOption.READ);
        this.userChannel = FileChannel.open(blockPath.resolve("user.bin"), StandardOpenOption.READ);
        this.actionChannel = FileChannel.open(blockPath.resolve("action.bin"), StandardOpenOption.READ);
    }

    public BlockMetadata getMetadata() {
        return metadata;
    }

    public List<Long> readTimestamps() throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate((int) tsChannel.size());
        tsChannel.read(buffer);
        buffer.flip();
        List<Long> ts = new ArrayList<>(metadata.getRowCount());
        long prev = 0;
        for (int i = 0; i < metadata.getRowCount(); i++) {
            long delta = VarInt.readUnsigned(buffer);
            if (i == 0) {
                prev = delta;
            } else {
                prev += delta;
            }
            ts.add(prev);
        }
        return ts;
    }

    public int[] readUserCodes() throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate((int) userChannel.size());
        userChannel.read(buffer);
        buffer.flip();
        int[] users = new int[metadata.getRowCount()];
        for (int i = 0; i < metadata.getRowCount(); i++) {
            users[i] = buffer.getInt();
        }
        return users;
    }

    public int[] readActionCodes() throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate((int) actionChannel.size());
        actionChannel.read(buffer);
        buffer.flip();
        int[] actions = new int[metadata.getRowCount()];
        for (int i = 0; i < metadata.getRowCount(); i++) {
            actions[i] = buffer.getInt();
        }
        return actions;
    }

    @Override
    public void close() throws IOException {
        tsChannel.close();
        userChannel.close();
        actionChannel.close();
    }
}
