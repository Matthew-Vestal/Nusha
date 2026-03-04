public class TextManager {
    final private String text;
    private int position;

    public TextManager(String input) {
        text = input;
    }

    public boolean isAtEnd() {
        return position >= text.length();
    }

    public char PeekCharacter() {
        if(isAtEnd()) {
            return '\0';
        }
        return text.charAt(position);
    }

    public char PeekCharacter(int dist) {
        int peekedPosition =  position + dist;
        if(peekedPosition >= text.length()) {
            return '\0';
        }
        return text.charAt(peekedPosition);
    }

    public char GetCharacter() {
        if(isAtEnd()) {
            return '\0';
        }
        return text.charAt(position++);
    }
}
