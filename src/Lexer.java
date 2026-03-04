import AST.*;

import javax.swing.*;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;

public class Lexer {
    private final TextManager textManager;
    private final HashMap<String, Token.TokenTypes> keywords = new HashMap<>();
    private final HashMap<String, Token.TokenTypes> punctuations = new HashMap<>();
    private int lineNumber = 1;
    private int columnNumber = 1;
    private final LinkedList<Integer> indentLevels = new LinkedList<>();

    public Lexer(String input) {
        textManager = new TextManager(input);
        keywords.put("var",  Token.TokenTypes.VAR);
        keywords.put("unique",  Token.TokenTypes.UNIQUE);
        punctuations.put("=",  Token.TokenTypes.EQUAL);
        punctuations.put("!=",  Token.TokenTypes.NOTEQUAL);
        punctuations.put("{", Token.TokenTypes.LEFTCURLY);
        punctuations.put("}",  Token.TokenTypes.RIGHTCURLY);
        punctuations.put("[", Token.TokenTypes.LEFTBRACE);
        punctuations.put("]",  Token.TokenTypes.RIGHTBRACE);
        punctuations.put(",", Token.TokenTypes.COMMA);
        punctuations.put(":",  Token.TokenTypes.COLON);
        punctuations.put("=>",  Token.TokenTypes.YIELDS);
        punctuations.put(".", Token.TokenTypes.DOT);
        //Initializes the indent stack with 0.
        indentLevels.push(0);
    }

    public LinkedList<Token> Lex() throws SyntaxErrorException {
        LinkedList<Token> listOfTokens = new LinkedList<>();
        while(!textManager.isAtEnd()) {
            char character = textManager.PeekCharacter();
            if (Character.isLetter(character)) {
                listOfTokens.add(readWord());
            }
            else if (Character.isDigit(character)) {
                listOfTokens.add(readNumber());
            }
            else if (character == '.') {
                char next = textManager.PeekCharacter(1);
                if (Character.isDigit(next)) {
                    listOfTokens.add(readNumber());
                }
                else {
                    listOfTokens.add(readPunctuation());
                }
            }
            //Checks for both single punctuation and double punctuation (!= and =>)
            else if (punctuations.containsKey(String.valueOf(character)) || punctuations.containsKey(String.valueOf(character) + String.valueOf(textManager.PeekCharacter(1)))) {
                listOfTokens.add(readPunctuation());
            }
            else if (character == '\n') {
                listOfTokens.add(new Token(Token.TokenTypes.NEWLINE, lineNumber, columnNumber));
                int startingColumn = columnNumber;
                advanceCharacter();

                //Deals with indents and dedents at the start of a new line.
                int spaces = 0;
                while (!textManager.isAtEnd() && Character.isWhitespace(textManager.PeekCharacter())) {
                    char whitespaceCharacter = textManager.PeekCharacter();
                    if (whitespaceCharacter == ' ') {
                        spaces++;
                        textManager.GetCharacter();
                        columnNumber++;
                    }
                    else if (whitespaceCharacter == '\t') {
                        spaces += 4;
                        textManager.GetCharacter();
                        columnNumber += 4;
                    }
                    //Deals with blank lines so indents and dedents are taken care of properly.
                    else if (whitespaceCharacter == '\n') {
                        listOfTokens.add(new Token(Token.TokenTypes.NEWLINE, lineNumber, columnNumber));
                        advanceCharacter();
                        spaces = 0;
                        startingColumn = columnNumber;
                    }
                    else {
                        break;
                    }
                }
                if (spaces % 4 != 0) {
                    throw new SyntaxErrorException("Indentation error", lineNumber, startingColumn);
                }

                int newIndent = spaces / 4;
                int currentIndent = indentLevels.peek();
                if (newIndent > currentIndent) {
                    indentLevels.push(newIndent);
                    listOfTokens.add(new Token(Token.TokenTypes.INDENT, lineNumber, startingColumn));
                }
                else if (newIndent < currentIndent) {
                    while (indentLevels.size() > 1 && indentLevels.peek() > newIndent) {
                        indentLevels.pop();
                        listOfTokens.add(new Token(Token.TokenTypes.DEDENT, lineNumber, startingColumn));
                    }
                    //Checks for proper indentation after dedent loop.
                    if (indentLevels.isEmpty() || indentLevels.peek() != newIndent) {
                        throw new SyntaxErrorException("Indentation error", lineNumber, startingColumn);
                    }
                }
            }
            else if (Character.isWhitespace(character)) {
                advanceCharacter();
            }
            else {
                throw new SyntaxErrorException("Unexpected character", lineNumber, columnNumber);
            }
        }
        while (indentLevels.size() > 1) {
            indentLevels.pop();
            listOfTokens.add(new Token(Token.TokenTypes.DEDENT, lineNumber, columnNumber));
        }
        listOfTokens.add(new Token(Token.TokenTypes.NEWLINE, lineNumber, columnNumber));
        return listOfTokens;
    }

    public Token readWord() {
        StringBuilder buffer = new StringBuilder();
        int startingColumn = columnNumber;
        while(!textManager.isAtEnd() && Character.isLetterOrDigit(textManager.PeekCharacter())) {
            buffer.append(advanceCharacter());
        }
        String word = buffer.toString();
        return new Token(keywords.getOrDefault(word, Token.TokenTypes.IDENTIFIER), lineNumber, startingColumn, word);
    }

    public Token readNumber() {
        StringBuilder buffer = new StringBuilder();
        int startingColumn = columnNumber;
        boolean hasDecimal = false;
        while(!textManager.isAtEnd()) {
            char character = textManager.PeekCharacter();
            if(Character.isDigit(character)) {
                buffer.append(advanceCharacter());
            }
            //Updates flags so numbers with more than one decimal are not allowed.
            else if(character == '.' && !hasDecimal && Character.isDigit(textManager.PeekCharacter(1)) ) {
                hasDecimal = true;
                buffer.append(advanceCharacter());
            }
            else {
                break;
            }
        }
        return new Token(Token.TokenTypes.NUMBER, lineNumber, startingColumn, buffer.toString());
    }

    public Token readPunctuation() throws SyntaxErrorException {
        int startingColumn = columnNumber;
        String firstPunctuation = String.valueOf(textManager.PeekCharacter());
        String secondPunctuation =  String.valueOf(textManager.PeekCharacter(1));
        String combinedPunctuation = firstPunctuation + secondPunctuation;
        if (punctuations.containsKey(combinedPunctuation)) {
            advanceCharacter();
            advanceCharacter();
            return new Token(punctuations.get(combinedPunctuation),  lineNumber, startingColumn, combinedPunctuation);
        }
        else if(punctuations.containsKey(firstPunctuation)) {
            advanceCharacter();
            return new Token(punctuations.get(firstPunctuation), lineNumber, startingColumn, firstPunctuation);
        }
        else throw new SyntaxErrorException("Unknown Symbol", lineNumber, startingColumn);
    }

    //Helper method for advancing the character, will detect newlines and tabs.
    public char advanceCharacter() {
        char character = textManager.GetCharacter();
        if(character == '\n') {
            lineNumber++;
            columnNumber = 1;
        }
        else if(character == '\t') {
            columnNumber += 4;
        }
        else {
            columnNumber++;
        }
        return character;
    }
}
