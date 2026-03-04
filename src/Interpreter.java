import AST.*;
import java.util.*;

public class Interpreter {
    private HashMap<String, String[]> definitions = new HashMap<>();
    private HashMap<String, LinkedList<Entry>> structDefinitions = new HashMap<>();
    private HashMap<String, structInstance[]> structVariables = new HashMap<>();
    private HashMap<String, variableInstance[]> varVariables = new  HashMap<>();

    public void Interpret(Nusha tree) throws Exception {
        populateDefinitions(tree.definitions.definition);
        populateVariableDeclarations(tree.variables.variable);
        calculatePermutations(tree.rules.rule);
    }

    private void calculatePermutations(LinkedList<Rule> rules) {
        ArrayList<variableInstance> variableList = new ArrayList<>();
        for(structInstance[] array : structVariables.values()) {
            for(structInstance instance : array) {
                variableList.addAll(instance.variableInstances.values());
            }
        }
        for(variableInstance[] array : varVariables.values()) {
            variableList.addAll(Arrays.asList(array));
        }
        variableInstance[] variables = variableList.toArray(new variableInstance[0]);
        addToUniqueWith(variables);
        long permutations = 1;
        for(variableInstance variable : variables) {
            permutations *= definitions.get(variable.definition).length;
        }
        for(int i = 0; i < permutations; i++) {
            if(!checkUniqueness(variables)) {
                incrementVariables(variables);
                continue;
            }

            boolean allRulePass = true;
            for(Rule r : rules) {
                if(!runRule(r)) {
                    allRulePass = false;
                    break;
                }
            }
            if(allRulePass) {
                printVariables();
                break;
            }
            incrementVariables(variables);
        }
    }

    private void incrementVariables(variableInstance[] variables) {
        for (int i = 0; i < variables.length; i++) {
            variableInstance var = variables[i];
            int options = definitions.get(var.definition).length;
            var.currentValue++;
            if (var.currentValue < options) {
                break;
            }
            var.currentValue = 0;
        }
    }

    private boolean checkUniqueness(variableInstance[] variables) {
        for(int i = 0; i < variables.length; i++) {
            variableInstance instanceA = variables[i];
            if(!instanceA.unique) {
                continue;
            }
            for(variableInstance instanceB : instanceA.uniqueWith) {
                if(instanceA.currentValue ==  instanceB.currentValue) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean runRule(Rule rule) {
        boolean match = false;
        if(rule.thens.isEmpty()) {
            match = evaluateExpression(rule.expression);
        }
        else {
            match = findMatch(rule);
        }
        return match;
    }

    private boolean evaluateExpression(Expression expression) {
        variableInstance left = evaluateVariableReference(expression.left);
        boolean isEquals = (expression.op.type == Op.OpTypes.Equal);
        boolean rightIsVariableReference = expression.right.vrmodifier.isPresent() || varVariables.containsKey(expression.right.variableName) || structVariables.containsKey(expression.right.variableName);
        if(rightIsVariableReference) {
            variableInstance right = evaluateVariableReference(expression.right);
            return isEquals ? (left.currentValue == right.currentValue) : (left.currentValue != right.currentValue);
        }
        String[] options = definitions.get(left.definition);
        int optionIndex = -1;
        String optionName = expression.right.variableName;
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(optionName)) {
                optionIndex = i;
                break;
            }
        }
        if (optionIndex == -1)
            throw new RuntimeException("Unknown option: " + optionName);
        return isEquals ? (left.currentValue == optionIndex) : (left.currentValue != optionIndex);
    }

    private variableInstance evaluateVariableReference(VariableReference ref) {
        if (ref.vrmodifier.isEmpty()) {
            variableInstance[] arr = varVariables.get(ref.variableName);
            if(arr != null && arr.length > 0) {
                return arr[0];
            }
        }
        structInstance[] structArr = structVariables.get(ref.variableName);
        VRModifier mod = ref.vrmodifier.get();
        structInstance currentStruct = null;
        variableInstance currentVar = null;
        while (mod != null) {
            if (!mod.dot) {
                int index = Integer.parseInt(mod.size);
                currentStruct = structArr[index];
            } else {
                String field = mod.part.get();
                currentVar = currentStruct.variableInstances.get(field);
            }
            mod = mod.vrmodifier.orElse(null);
        }
        return currentVar;
    }


    private boolean findMatch(Rule rule) {
        Expression ifExpr = rule.expression;
        String structName = ifExpr.left.variableName;
        structInstance[] array = structVariables.get(structName);
        for (int i = 0; i < array.length; i++) {
            VariableReference clonedLeft = cloneVariableReference(ifExpr.left);
            VRModifier firstMod = clonedLeft.vrmodifier.orElse(null);
            if (firstMod == null) {
                continue;
            }
            if (firstMod.dot) {
                VRModifier idxMod = new VRModifier();
                idxMod.dot = false;
                idxMod.size = Integer.toString(i);
                idxMod.part = Optional.empty();
                idxMod.vrmodifier = Optional.of(firstMod);
                clonedLeft.vrmodifier = Optional.of(idxMod);
            } else {
                firstMod.size = Integer.toString(i);
            }
            Expression clonedIf = new Expression();
            clonedIf.left = clonedLeft;
            clonedIf.op = ifExpr.op;
            clonedIf.right = ifExpr.right;
            if (!evaluateExpression(clonedIf)) {
                continue;
            }
            boolean allThenPassed = true;
            for (Expression thenExpr : rule.thens) {
                VariableReference clonedThenLeft = cloneVariableReference(thenExpr.left);
                VRModifier thenFirst = clonedThenLeft.vrmodifier.orElse(null);
                if (thenFirst == null) {
                    allThenPassed = false;
                    break;
                }
                if (thenFirst.dot) {
                    VRModifier thenIdx = new VRModifier();
                    thenIdx.dot = false;
                    thenIdx.size = Integer.toString(i);
                    thenIdx.part = Optional.empty();
                    thenIdx.vrmodifier = Optional.of(thenFirst);
                    clonedThenLeft.vrmodifier = Optional.of(thenIdx);
                } else {
                    thenFirst.size = Integer.toString(i);
                }
                Expression clonedThen = new Expression();
                clonedThen.left = clonedThenLeft;
                clonedThen.op = thenExpr.op;
                clonedThen.right = thenExpr.right;
                if (!evaluateExpression(clonedThen)) {
                    allThenPassed = false;
                    break;
                }
            }
            if (allThenPassed) {
                return true;
            }
        }
        return false;
    }

    private VariableReference cloneVariableReference(VariableReference vr) {
        VariableReference copy = new VariableReference();
        copy.variableName = vr.variableName;
        if (vr.vrmodifier.isPresent()) {
            copy.vrmodifier = Optional.of(cloneVRModifier(vr.vrmodifier.get()));
        } else {
            copy.vrmodifier = Optional.empty();
        }
        return copy;
    }

    private VRModifier cloneVRModifier(VRModifier mod) {
        VRModifier m = new VRModifier();
        m.dot = mod.dot;
        m.part = mod.part.isPresent() ? Optional.of(mod.part.get()) : Optional.empty();
        m.size = mod.size;
        if (mod.vrmodifier.isPresent()) {
            m.vrmodifier = Optional.of(cloneVRModifier(mod.vrmodifier.get()));
        } else {
            m.vrmodifier = Optional.empty();
        }
        return m;
    }

    private void addToUniqueWith(variableInstance[] variables) {
        for(int i = 0; i < variables.length; i++) {
            variableInstance instanceA =  variables[i];
            if(!instanceA.unique) {
                continue;
            }
            for(int j = 0; j < variables.length; j++) {
                variableInstance instanceB =  variables[j];
                if(!instanceB.unique || instanceA ==  instanceB) {
                    continue;
                }
                if(instanceA.definition.equals(instanceB.definition)) {
                    instanceA.uniqueWith.add(instanceB);
                }
            }
        }
    }

    private void populateVariableDeclarations(LinkedList<Variable> variable) {
        for (Variable v : variable) {
            if (definitions.containsKey(v.type)) {
                int size = 1;
                if(v.size.isPresent()) {
                    size = Integer.parseInt(v.size.get());
                }
                variableInstance[] varArray = new variableInstance[size];
                for(int i = 0; i < size; i++) {
                    variableInstance var = new variableInstance();
                    var.definition = v.type;
                    var.currentValue = 0;
                    var.unique = false;
                    varArray[i] = var;
                }
                varVariables.put(v.variableName, varArray);
            }
            else if(structDefinitions.containsKey(v.type)) {
                int size = 1;
                if(v.size.isPresent()) {
                    size = Integer.parseInt(v.size.get());
                }
                LinkedList<Entry> entries = structDefinitions.get(v.type);
                structInstance[] structArray = new structInstance[size];
                for(int i = 0; i < size; i++) {
                    structInstance struct = new structInstance();
                    for(Entry e : entries) {
                        variableInstance var = new variableInstance();
                        var.definition = e.type;
                        var.currentValue = 0;
                        var.unique = e.unique;
                        struct.variableInstances.put(e.name, var);
                    }
                    structArray[i] = struct;
                }
                structVariables.put(v.variableName, structArray);
            }
        }
    }

    private void populateDefinitions(LinkedList<Definition> definition) {
        for (Definition d : definition) {
            if(d.choices.isPresent()) {
                definitions.put(d.definitionName, d.choices.get().choice.toArray(new String[0]));
            }
            else if(d.nstruct.isPresent()) {
                structDefinitions.put(d.definitionName, d.nstruct.get().entry);
            }
        }
    }

    private void printVariables() {
        for (String structName : structVariables.keySet()) {
            System.out.println("SUCCESS:");
            structInstance[] arr = structVariables.get(structName);
            for (int i = 0; i < arr.length; i++) {
                structInstance st = arr[i];
                for (String name : st.variableInstances.keySet()) {
                    variableInstance vi = st.variableInstances.get(name);
                    String[] options = definitions.get(vi.definition);
                    if (options != null) {
                        System.out.println(structName + "[" + i + "]." + name + " = " + options[vi.currentValue]);
                    }
                }
                System.out.println();
            }
        }
    }

    class variableInstance {
        String definition;
        int currentValue;
        boolean unique;
        ArrayList<variableInstance> uniqueWith = new ArrayList<>();
    }

    class structInstance {
        HashMap<String, variableInstance> variableInstances = new HashMap<>();
    }
}
