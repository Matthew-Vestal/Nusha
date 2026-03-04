import AST.Token;
import java.util.LinkedList;
import java.util.Optional;

public class TokenManager {
    private LinkedList<Token> tokens;

    public TokenManager(LinkedList<Token> tokens) {
        this.tokens = tokens;
    }

    public int getLine() {
        if(tokens.isEmpty()) {
            return -1;
        }
        return tokens.getFirst().LineNumber;
    }

    public int getColumn() {
        if(tokens.isEmpty()) {
            return -1;
        }
        return tokens.getFirst().ColumnNumber;
    }

    public boolean Done() {
        return false;
    }

    public Optional<Token> MatchAndRemove(Token.TokenTypes t) {
        if(tokens.getFirst().Type.equals(t)) {
            Token tempToken = tokens.getFirst();
            tokens.removeFirst();
            return Optional.of(tempToken);
        }
        return Optional.empty();
    }

    public Optional<Token> Peek (int i) {
        if(i < tokens.size()) {
            return Optional.of(tokens.get(i));
        }
        return Optional.empty();
    }
}
