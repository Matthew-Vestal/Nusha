# Nusha Lexer, Parser, and Interpreter (Java)

## A compiler and interpreter for a custom programming language called Nusha designed for solving basic logic puzzles.

This project was created for ICSI311 - Principles of Programming Languages. 

Nusha is a unique language with custom data structures designed specifically for puzzles. Some of the features include:

* Indentation based code blocks
* Definition objects with a collection of choices inside them (Author = {Alice, Bob, Carol, David})
* Entry objects that have an optional unique modifier, definition type, and name (unique Author a)
* Struct objects that hold a collection of entries (Story = [unique Author a, unique Pet p])
* Variable objects that are a collection of structs (var Stories: Story[4])
* An expression object to set a constraint (Stories[0].a = Alice)
* A rule object to set an implies constraint (Stories.a = alice => Stories.h != Red)
