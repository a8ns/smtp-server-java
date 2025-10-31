package de.tuberlin.vs_12;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.LinkedList;
import java.util.Queue;

public class MessageWriter {
    private final Queue<ByteBuffer> OutboundMessages;
    private final SocketChannel clientChannel;
    private ByteBuffer sendBuffer;

    MessageWriter(SocketChannel channel) {
        this.OutboundMessages = new LinkedList<>();
        this.clientChannel = channel;
        this.sendBuffer = ByteBuffer.allocate(1000);
    }

    public void enqueueMessage(String newMessage) {
        Charset charset = StandardCharsets.US_ASCII;
        ByteBuffer preparedMessage = ByteBuffer.wrap(newMessage.getBytes(StandardCharsets.US_ASCII));
        this.OutboundMessages.add(preparedMessage);
    }

    public void writeToChannel() throws IOException {
        //wenn es Message in Queue gibt → versuchen, die hinzufügen
        if(!this.OutboundMessages.isEmpty()) {
            //checken, ob sendBuffer kann noch die ganze Message erhalten.
            //Annahme, dass kein von unseren String ist großer als 1000B
            if (this.OutboundMessages.peek().remaining() <= this.sendBuffer.remaining()) {
                ByteBuffer message = this.OutboundMessages.poll();
                this.sendBuffer.put(message);
            }
        }

        //write to channel.
        this.sendBuffer.flip();
        int bytesWritten = this.clientChannel.write(this.sendBuffer);
        this.sendBuffer.compact();
    }

    public boolean isEmpty() {
        //wegen compact() wird das sendBuffer leer, wenn position = 0
        return this.OutboundMessages.isEmpty() && (this.sendBuffer.position() == 0);
    }
}
