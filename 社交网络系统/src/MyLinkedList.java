import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MyLinkedList<E> {
    private static class Node<E> {
        private E data;
        private Node<E> prev;
        private Node<E> next;

        Node(Node<E> prev, E data, Node<E> next) {
            this.prev = prev;
            this.data = data;
            this.next = next;
        }
    }

    private Node<E> head;
    private Node<E> tail;
    private int size;

    private final HashMap<E, Set<Node<E>>> idToNodesMap;

    public MyLinkedList() {
        head = null;
        tail = null;
        size = 0;

        idToNodesMap = new HashMap<>();
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public boolean contains(E e) {
        return idToNodesMap.containsKey(e);
    }

    public void add(E e) {
        addLast(e);
    }

    public void add(int index, E element) {
        if (index == size) {
            addLast(element);
        } else {
            addBefore(element, node(index));
        }
    }

    private void addLast(E e) {
        Node<E> newNode = new Node<>(tail, e, null);
        if (tail == null) {
            head = newNode;
        } else {
            tail.next = newNode;
        }
        tail = newNode;
        idToNodesMap.computeIfAbsent(e, k -> new HashSet<>()).add(newNode);
        size++;
    }

    private void addBefore(E e, Node<E> currentNode) {
        Node<E> predNode = currentNode.prev;
        Node<E> newNode = new Node<>(predNode, e, currentNode);
        currentNode.prev = newNode;
        if (predNode == null) {
            head = newNode;
        } else {
            predNode.next = newNode;
        }
        idToNodesMap.computeIfAbsent(e, k -> new HashSet<>()).add(newNode);
        size++;
    }

    public void remove(E e) {
        Set<Node<E>> currentNodes = idToNodesMap.get(e);
        if (currentNodes == null) {
            return;
        }
        for (Node<E> currentNode : currentNodes) {
            unlink(currentNode);
        }
        idToNodesMap.remove(e);
    }

    public void clear() {
        head = null;
        tail = null;
        size = 0;
        idToNodesMap.clear();
    }

    public E get(int index) {
        return node(index).data;
    }

    private void unlink(Node<E> current) {
        Node<E> prev = current.prev;
        Node<E> next = current.next;

        if (prev == null) {
            head = next;
        } else {
            prev.next = next;
            current.prev = null;
        }

        if (next == null) {
            tail = prev;
        } else {
            next.prev = prev;
            current.next = null;
        }

        current.data = null;
        size--;
    }

    private Node<E> node(int index) {
        Node<E> current;
        if (index < (size >> 1)) {
            current = head;
            for (int i = 0; i < index; i++) {
                current = current.next;
            }
        } else {
            current = tail;
            for (int i = size - 1; i > index; i--) {
                current = current.prev;
            }
        }
        return current;
    }

    public List<E> toList() {
        List<E> list = new ArrayList<>();
        Node<E> current = head;
        while (current != null) {
            list.add(current.data);
            current = current.next;
        }
        return list;
    }

    public List<E> queryList() {
        List<E> list = new ArrayList<>();
        int max = Math.min(size, 5);
        for (int i = 0; i < max; i++) {
            list.add(get(i));
        }
        return list;
    }
}