package de.tuberlin.vs_12;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.LinkedList;
import java.util.Queue;

public class MessageReader {
    private final Queue<ByteBuffer> InBoundMessages;
    private final SocketChannel clientChannel;
    public ByteBuffer receiveBuffer;

    MessageReader(SocketChannel channel) {
        this.InBoundMessages = new LinkedList<>();
        this.clientChannel = channel;
        this.receiveBuffer = ByteBuffer.allocate(1000);
    }

}
