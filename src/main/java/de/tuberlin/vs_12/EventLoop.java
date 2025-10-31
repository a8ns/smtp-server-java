package de.tuberlin.vs_12;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Set;

public class EventLoop {
    ArrayList<SocketChannel> socketChannels;

    public void start() throws IOException {
        //selector gibt ein Set von keys zurück, die ein Mix aus Server und client Keys ist
        Selector selector = Selector.open();

        //Server set up
        // TODO open() braucht ein try block?
        /**
         * Part 1
         */
        ServerSocketChannel serverSocketChannel = ServerSocketChannel.open();
        serverSocketChannel.socket().bind(new InetSocketAddress(Configuration.getPort()));
        serverSocketChannel.configureBlocking(false);
        serverSocketChannel.register(selector, SelectionKey.OP_ACCEPT);

        while(true){
            if(selector.select() == 0) continue;

            Set<SelectionKey> selectedKeys = selector.selectedKeys();
            Iterator<SelectionKey> iter = selectedKeys.iterator();

            while(iter.hasNext()) {
                //quang
                SelectionKey key = iter.next();
                /* check ready set of channel */
                //OP_ACCEPT von server -> neue Client-Verbindungen akzeptieren
                if (key.isAcceptable()) {
                    ServerSocketChannel sock = (ServerSocketChannel) key.channel();
                    SocketChannel client = sock.accept();
                    client.configureBlocking(false);
                    // zugriff auf session mit .attachment()
                    // Fokus auf nur Lesen bis zum vollständiger Message bekommen
                    SelectionKey cK = client.register(selector, SelectionKey.OP_READ, new Session(client));
                    Session s  = (Session) cK.attachment();
                    client.register(selector, SelectionKey.OP_READ | SelectionKey.OP_WRITE, s);
                    s.setState(Event.CONNECTED);
                    s.writer.enqueueMessage(s.getCurrentResponseStatus());
                    cK.interestOps(cK.interestOps() | SelectionKey.OP_WRITE); // enable OP_WRITE
                }

                //Aus Spezifikation sieht so aus, dass wir kein isConnectable braucht
                if (key.isReadable()) {
                    // channel ist verbindung zum client mit dem key
                    Session s = (Session) key.attachment();
                    // aus dem channel in den Buffer readen ->

                    s.readBuffer();
                    // if full => message Processor (den Buffer parsen)
                    if (s.getMessage().isFull()) {
                        try {
                            s.processMessage();
                        } catch (IllegalStateException e) {
                            s.setCurrentResponseStatus(SMTPResponseStatus.BAD_COMMAND_SEQUENCE);
                        }
                        //Message enqueue und lässt den server response schreiben
                        if (s.getState() != SessionState.PROCESSING_DATA) {
                            s.writer.enqueueMessage(s.getCurrentResponseStatus());
                            key.interestOps(key.interestOps() | SelectionKey.OP_WRITE); // enable OP_WRITE
                        }
                    }
                }

                if (key.isWritable()) {
                    // channel ist verbindung zum client mit dem key
                    Session s  = (Session) key.attachment();

                    //check: wenn alle Data received (SessionState = COMPLETING_TRANSACTION)-> write Mail (ruf auf writeFile)
                    //fertig mit schreiben -> disable OP_WRITE
                    if(s.writer.isEmpty()) {
                        key.interestOps(key.interestOps() & ~SelectionKey.OP_WRITE);
                        s.setCurrentResponseStatus(SMTPResponseStatus.DEFAULT);
                    } else {
                        //schreiben zu viel wie möglich
                        //Session > writeBuffer() macht schon alle
                        s.writer.writeToChannel();
                        if(s.getState() == SessionState.DISCONNECTED) {
                            key.channel().close();
                        }
                    }

                    //Check: if Data sind alle da -> send(save) mail
                    if(s.getState() == SessionState.COMPLETING_TRANSACTION) {
                        FileWriter fileWriter = new FileWriter(s.getMail());
                        fileWriter.saveMails();
                        s.setState(Event.MAIL_PROCESSED);
                    }
                }
                iter.remove();
            }
        }
    }
}