import AST.*;
import java.util.Optional;
import java.util.LinkedList;

public class  NushaFall2025Parser {
    private TokenManager tokenManager;

    public NushaFall2025Parser() {
    }

    public Optional<Nusha> Nusha(LinkedList<Token> tokens) throws SyntaxErrorException {
        tokenManager = new TokenManager(tokens);
        Variables variables = new Variables();
        Definitions definitions = new Definitions();
        Rules rules = new Rules();
        //Continues after an EBNF type is found to stop unnecessary checking.
        while(tokenManager.Peek(0).isPresent()) {
            skipNewlines();
            if(tokenManager.Peek(0).isEmpty()) {
                break;
            }
            Optional<Variable> variable = Variable();
            if(variable.isPresent()) {
                variables.variable.add(variable.get());
                continue;
            }
            Optional<Definition> definition = Definition();
            if(definition.isPresent()) {
                definitions.definition.add(definition.get());
                continue;
            }
            Optional<Rule> rule = Rule();
            if(rule.isPresent()) {
                rules.rule.add(rule.get());
                continue;
            }
            //General catch for any invalid syntax.
            throw new SyntaxErrorException("Invalid syntax", tokenManager.getLine(), tokenManager.getColumn());
        }
        Nusha nusha = new Nusha();
        nusha.variables = variables;
        nusha.definitions = definitions;
        nusha.rules = rules;
        return Optional.of(nusha);
    }

    //Variable = "var" IDENTIFIER ":" IDENTIFIER ( "[" NUMBER "]")? NEWLINE
    private Optional<Variable> Variable() throws SyntaxErrorException {
        skipNewlines();
        if(tokenManager.Peek(0).isEmpty() || !tokenManager.Peek(0).get().Type.equals(Token.TokenTypes.VAR)) {
            return Optional.empty();
        }
        tokenManager.MatchAndRemove(Token.TokenTypes.VAR);
        String name = require(Token.TokenTypes.IDENTIFIER).Value.get();
        require(Token.TokenTypes.COLON);
        String typeName = require(Token.TokenTypes.IDENTIFIER).Value.get();
        Optional<String> size = Optional.empty();
        if(tokenManager.Peek(0).isPresent() && tokenManager.Peek(0).get().Type.equals(Token.TokenTypes.LEFTBRACE)) {
            require(Token.TokenTypes.LEFTBRACE);
            size = require(Token.TokenTypes.NUMBER).Value;
            require(Token.TokenTypes.RIGHTBRACE);
        }
        RequireNewLine();
        Variable variableNode = new Variable();
        variableNode.variableName = name;
        variableNode.type = typeName;
        variableNode.size = size;
        return Optional.of(variableNode);
    }

    //Definition = IDENTIFIER "=" (Choices | Struct ) NEWLINE
    private Optional<Definition> Definition() throws SyntaxErrorException {
        skipNewlines();
        Optional<Token> firstToken = tokenManager.Peek(0);
        Optional<Token> secondToken = tokenManager.Peek(1);
        if(firstToken.isEmpty() || secondToken.isEmpty()) {
            return Optional.empty();
        }
        if(!firstToken.get().Type.equals(Token.TokenTypes.IDENTIFIER) || !secondToken.get().Type.equals(Token.TokenTypes.EQUAL)) {
            return Optional.empty();
        }
        String name = require(Token.TokenTypes.IDENTIFIER).Value.get();
        require(Token.TokenTypes.EQUAL);
        Optional<Choices> choices = Choices();
        Optional<NStruct> nstruct = NStruct();
        if(choices.isEmpty() && nstruct.isEmpty()) {
            throw new SyntaxErrorException("Expected choices or struct", tokenManager.getLine(), tokenManager.getColumn());
        }
        else if(choices.isPresent() && nstruct.isPresent()) {
            throw new SyntaxErrorException("Both choice and struct present", tokenManager.getLine(), tokenManager.getColumn());
        }
        RequireNewLine();
        Definition definitionNode = new Definition();
        definitionNode.definitionName = name;
        definitionNode.choices = choices;
        definitionNode.nstruct = nstruct;
        return Optional.of(definitionNode);
    }

    //Choices = "{" IDENTIFIER ( "," IDENTIFIER )*  "}"
    private Optional<Choices> Choices() throws SyntaxErrorException {
        Choices choicesNode = new Choices();
        if(tokenManager.Peek(0).isEmpty() || tokenManager.Peek(0).get().Type != Token.TokenTypes.LEFTCURLY) {
            return Optional.empty();
        }
        require(Token.TokenTypes.LEFTCURLY);
        choicesNode.choice.add(require(Token.TokenTypes.IDENTIFIER).Value.get());
        while(tokenManager.Peek(0).isPresent() && tokenManager.Peek(0).get().Type != Token.TokenTypes.RIGHTCURLY) {
            if(tokenManager.Peek(0).get().Type == Token.TokenTypes.COMMA) {
                tokenManager.MatchAndRemove(Token.TokenTypes.COMMA);
                choicesNode.choice.add(require(Token.TokenTypes.IDENTIFIER).Value.get());
            }
            else {
                throw new SyntaxErrorException("Expected comma or closing curly", tokenManager.getLine(), tokenManager.getColumn());
            }
        }
        require(Token.TokenTypes.RIGHTCURLY);
        return Optional.of(choicesNode);
    }

    //Struct = "[" Entry ( "," Entry )*  "]"
    private Optional<NStruct> NStruct() throws SyntaxErrorException {
        NStruct nstructNode = new NStruct();
        if(tokenManager.Peek(0).isEmpty() || tokenManager.Peek(0).get().Type != Token.TokenTypes.LEFTBRACE) {
            return Optional.empty();
        }
        require(Token.TokenTypes.LEFTBRACE);
        Optional<Entry> entry = Entry();
        if(entry.isEmpty()) {
            throw new SyntaxErrorException("Expected entry", tokenManager.getLine(), tokenManager.getColumn());
        }
        nstructNode.entry.add(entry.get());
        while(tokenManager.Peek(0).isPresent() && tokenManager.Peek(0).get().Type != Token.TokenTypes.RIGHTBRACE) {
            if(tokenManager.Peek(0).get().Type == Token.TokenTypes.COMMA) {
                tokenManager.MatchAndRemove(Token.TokenTypes.COMMA);
                Optional<Entry> entryInner = Entry();
                if(entryInner.isEmpty()) {
                    throw new SyntaxErrorException("Expected entry", tokenManager.getLine(), tokenManager.getColumn());
                }
                nstructNode.entry.add(entryInner.get());
            }
            else {
                throw new SyntaxErrorException("Expected comma or closing brace", tokenManager.getLine(), tokenManager.getColumn());
            }
        }
        require(Token.TokenTypes.RIGHTBRACE);
        return Optional.of(nstructNode);
    }

    //Entry = "unique"? IDENTIFIER IDENTIFIER
    private Optional<Entry> Entry() throws SyntaxErrorException {
        if(tokenManager.Peek(0).isEmpty() || (tokenManager.Peek(0).get().Type != Token.TokenTypes.UNIQUE && tokenManager.Peek(0).get().Type != Token.TokenTypes.IDENTIFIER)) {
            return Optional.empty();
        }
        Boolean unique = false;
        if(tokenManager.Peek(0).get().Type == Token.TokenTypes.UNIQUE) {
            require(Token.TokenTypes.UNIQUE);
            unique = true;
        }
        String type = require(Token.TokenTypes.IDENTIFIER).Value.get();
        String name = require(Token.TokenTypes.IDENTIFIER).Value.get();
        Entry entryNode = new Entry();
        entryNode.type = type;
        entryNode.name = name;
        entryNode.unique = unique;
        return Optional.of(entryNode);
    }

    //Rule = Expression ("=>" NEWLINE INDENT Expression* DEDENT)?
    private Optional<Rule> Rule() throws SyntaxErrorException {
        skipNewlines();
        Optional<Expression> expression = Expression();
        if(expression.isEmpty()) {
            return Optional.empty();
        }
        Rule ruleNode = new Rule();
        ruleNode.expression = expression.get();
        if(tokenManager.Peek(0).isPresent() && tokenManager.Peek(0).get().Type == Token.TokenTypes.YIELDS) {
            require(Token.TokenTypes.YIELDS);
            RequireNewLine();
            require(Token.TokenTypes.INDENT);
            Optional<Expression> expressionInner = Expression();
            while(expressionInner.isPresent()) {
                ruleNode.thens.add(expressionInner.get());
                expressionInner = Expression();
            }
            skipNewlines();
            require(Token.TokenTypes.DEDENT);
        }
        return Optional.of(ruleNode);
    }

    //Expression = VariableReference Op VariableReference
    private Optional<Expression> Expression() throws SyntaxErrorException {
        skipNewlines();
        Expression expressionNode = new Expression();
        Optional<VariableReference> variableReferenceLeft = variableReference();
        if(variableReferenceLeft.isEmpty()) {
            return(Optional.empty());
        }
        expressionNode.left = variableReferenceLeft.get();
        Optional<Op> op = Op();
        if(op.isEmpty()) {
            throw new  SyntaxErrorException("Expected op", tokenManager.getLine(), tokenManager.getColumn());
        }
        expressionNode.op = op.get();
        Optional<VariableReference> variableReferenceRight = variableReference();
        if(variableReferenceRight.isEmpty()) {
            throw new  SyntaxErrorException("Expected variable reference", tokenManager.getLine(), tokenManager.getColumn());
        }
        expressionNode.right = variableReferenceRight.get();
        return  Optional.of(expressionNode);
    }

    //VariableReference = IDENTIFIER  VRModifier?
    private Optional<VariableReference> variableReference() throws SyntaxErrorException {
        if(tokenManager.Peek(0).isPresent() && !tokenManager.Peek(0).get().Type.equals(Token.TokenTypes.IDENTIFIER)) {
            return Optional.empty();
        }
        VariableReference variableReferenceNode = new  VariableReference();
        variableReferenceNode.variableName = require(Token.TokenTypes.IDENTIFIER).Value.get();
        variableReferenceNode.vrmodifier = VRModifier();
        return Optional.of(variableReferenceNode);
    }

    //Op = "=" | "!="
    private Optional<Op> Op() throws SyntaxErrorException {
        Optional<Token> token = tokenManager.Peek(0);
        Op opNode = new Op();
        if (token.isEmpty()) {
            throw new SyntaxErrorException("Expected token", tokenManager.getLine(), tokenManager.getColumn());
        } else if (token.get().Type.equals(Token.TokenTypes.EQUAL)) {
            require(Token.TokenTypes.EQUAL);
            opNode.type = Op.OpTypes.Equal;
        } else if (token.get().Type.equals(Token.TokenTypes.NOTEQUAL)) {
            require(Token.TokenTypes.NOTEQUAL);
            opNode.type = Op.OpTypes.NotEqual;
        } else {
            throw new SyntaxErrorException("Expected EQUAL or NOTEQUAL", tokenManager.getLine(), tokenManager.getColumn());
        }
        return Optional.of(opNode);
    }

    //VRModifier = "." IDENTIFIER VRModifier? | ( "[" NUMBER "]") VRModifier?
    private Optional<VRModifier> VRModifier() throws SyntaxErrorException {
        VRModifier vrModifierNode = new VRModifier();
        if (tokenManager.Peek(0).isEmpty() || (!tokenManager.Peek(0).get().Type.equals(Token.TokenTypes.DOT) && !tokenManager.Peek(0).get().Type.equals(Token.TokenTypes.LEFTBRACE))) {
            return Optional.empty();
        }
        if(tokenManager.Peek(0).get().Type.equals(Token.TokenTypes.DOT)) {
            require(Token.TokenTypes.DOT);
            vrModifierNode.dot = true;
            vrModifierNode.part = require(Token.TokenTypes.IDENTIFIER).Value;
            vrModifierNode.vrmodifier = VRModifier();
        }
        else if(tokenManager.Peek(0).get().Type.equals(Token.TokenTypes.LEFTBRACE)) {
            require(Token.TokenTypes.LEFTBRACE);
            vrModifierNode.size = require(Token.TokenTypes.NUMBER).Value.get();
            require(Token.TokenTypes.RIGHTBRACE);
            vrModifierNode.vrmodifier = VRModifier();
        }
        else {
            throw new SyntaxErrorException("Expected dot or leftbrace", tokenManager.getLine(), tokenManager.getColumn());
        }
        return Optional.of(vrModifierNode);
    }

    private Token require(Token.TokenTypes tokenType) throws SyntaxErrorException {
        Optional<Token> token = tokenManager.Peek(0);
        if(token.isEmpty()) {
            throw new SyntaxErrorException("Expected " + tokenType.toString() + " but got end of file", 0, 0);
        }
        if(!token.get().Type.equals(tokenType)) {
            throw new SyntaxErrorException("Expected " + tokenType.toString(), tokenManager.getLine(), tokenManager.getColumn());
        }
        Token tempToken = token.get();
        tokenManager.MatchAndRemove(tokenType);
        return tempToken;
    }

    private void RequireNewLine() throws SyntaxErrorException {
        if (tokenManager.Peek(0).isPresent() && tokenManager.Peek(0).get().Type.equals(Token.TokenTypes.NEWLINE)) {
            tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE);
            return;
        }
        throw new SyntaxErrorException("Expected NEWLINE", tokenManager.getLine(), tokenManager.getColumn());
    }

    private void skipNewlines() {
        while(tokenManager.Peek(0).isPresent() && tokenManager.Peek(0).get().Type == Token.TokenTypes.NEWLINE) {
            tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE);
        }
    }
}
