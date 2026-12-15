"""Pygments lexers for XDL (configuration, .xdl) and XDLS (schema, .xdls).

The rules follow the tokens of the XDL language server, which the editors and the playground color:
the lexers of the two languages (`PublicLexer.kt` in `:xdl-schema` and `:xdl-data`), and the passes
over a parsed file (`SemanticTokensXdls.kt` and `SemanticTokensXdl.kt` in `:xdl-lsp-core`). A lexer
reads no parse and resolves no name, so where the server does, these rules approximate it from the
text, by position and by case. The token types are chosen so that Material for MkDocs' code colors
apply, with the overrides of `docs/assets/css/xdl.css`.
"""
import re

from pygments.lexer import RegexLexer, bygroups, default
from pygments.token import (
    Comment, Keyword, Name, Number, Operator, Punctuation, String, Text, Whitespace,
)

__all__ = ["XdlLexer", "XdlsLexer"]

# A reference to a declaration in a doc comment, as IntelliJ's color key CLASS_REFERENCE.
# Pygments gives it the CSS class `nc-Reference`.
ClassReference = Name.Class.Reference

_LITERALS = [
    (r'r"[^"]*"', String),
    (r'"(?:\\.|[^"\\\n])*"', String.Double),
    (r":[A-Za-z_][\w.-]*", String.Symbol),
    (r"\b\d+\.\d+\b", Number.Float),
    (r"\b\d+\b", Number.Integer),
]

# The reference forms of a schema doc comment (`docs/specs/xdls-doc-references.md` §2 in gradle/xdl):
# `[Name]` and `[display text][Name]`, where `Name` is an optional kind prefix and a dotted path,
# whose last segment can be the shape of a union branch, `[]` or `[:]`.
_IDENT = r"[A-Za-z_][A-Za-z0-9_]*"
_REF_NAME = (
    r"(?P<prefix>(?:root|extension):)?"
    rf"(?P<path>{_IDENT}(?:\.{_IDENT})*)"
    r"(?P<shape>\.\[:?\])?"
)
_TWO_PART_REF = rf"(?P<open>\[[^\[\]\n]*\]\[){_REF_NAME}(?P<close>\])(?!\()"
_SHORTCUT_REF = rf"(?P<open>\[){_REF_NAME}(?P<close>\])(?![\[(])"

# A declaration at the start of a line of a schema, with its keyword and its name.
_DECLARATION = re.compile(
    rf"^[ \t]*(?:closed[ \t]+)?(root|record|trait|extension|type)[ \t]+({_IDENT})", re.M,
)


def _reference(lexer, match):
    """The tokens of a reference: the server colors its path, not its brackets, prefix or shape.

    The server resolves the path, and colors it as what it names: a root, a record, a trait or an
    extension as a class, an alias as a type, and a member as a property. These rules resolve a
    one-segment path against the declarations of the snippet. Else a path names a declaration
    when it has a kind prefix or its last segment is capitalized, and a member otherwise.
    """
    prefix, path = match.group("prefix"), match.group("path")
    last = path.rsplit(".", 1)[-1]
    declared = getattr(lexer, "declarations", {}).get(path)
    if prefix:
        kind = ClassReference
    elif declared:
        kind = Name.Class if declared == "type" else ClassReference
    else:
        kind = ClassReference if last[0].isupper() else Name.Attribute
    for group in ("open", "prefix", "path", "shape", "close"):
        text = match.group(group)
        if text:
            yield match.start(group), kind if group == "path" else String.Doc, text


class XdlsLexer(RegexLexer):
    """The XDL schema language."""

    name = "XDLS"
    aliases = ["xdls"]
    filenames = ["*.xdls"]

    def get_tokens_unprocessed(self, text, stack=("root",)):
        # The declarations of the snippet, by name, for the references of its doc comments.
        self.declarations = {m.group(2): m.group(1) for m in _DECLARATION.finditer(text)}
        yield from super().get_tokens_unprocessed(text, stack)

    tokens = {
        "root": [
            # A fenced code block in doc comments is opaque: it holds no reference.
            (r"///[ \t]*(?:```|~~~)[^\n]*\n", String.Doc, "doc-fence"),
            (r"///", String.Doc, "doc"),
            (r"//[^\n]*", Comment.Single),
            *_LITERALS,
            # Before keywords: schema keywords are contextual, so `for: String`
            # declares a property even though `for` is keyword-shaped. Its type follows.
            (
                r"([a-z_][A-Za-z0-9_]*)([ \t]*)(:)",
                bygroups(Name.Attribute, Whitespace, Punctuation),
                "type",
            ),
            # `closed` is a modifier only right before the keyword of a declaration;
            # anywhere else it is an ordinary name, as the specification says.
            (r"\bclosed\b(?=\s+(?:root|record|trait|extension)\b)", Keyword),
            # The name of a declaration is a type, whatever its case, as `record case`.
            (
                rf"\b(type)([ \t]+)({_IDENT})([ \t]*)(=)",
                bygroups(Keyword, Whitespace, Name.Class, Whitespace, Operator),
                "type",
            ),
            (
                rf"\b(root|record|trait|extension|type)([ \t]+)({_IDENT})",
                bygroups(Keyword, Whitespace, Name.Class),
            ),
            # Traits follow `with` and `for`, and a branch of a union follows `|`.
            (r"\b(?:with|for)\b", Keyword, "type"),
            (r"\|", Operator, "type"),
            # The server colors every segment of a package or an import name as a namespace.
            (r"\b(?:package|import)\b", Keyword, "qualified-name"),
            # The server colors `matches` and `in` of a refinement as operators.
            (r"\b(?:matches|in)\b", Operator.Word),
            (r"\b(?:root|record|trait|extension|type|where|it|length|true|false)\b", Keyword),
            # `default`, the type of a rule of defaults, is a type name, not a keyword.
            (r"\bdefault\b", Name.Class),
            # A segment of a qualified type name before its last one is a namespace.
            (rf"{_IDENT}(?=\.[A-Za-z_])", Name.Namespace),
            (r"\b[A-Z][A-Za-z0-9_]*\b", Name.Class),
            (r"[a-z_][A-Za-z0-9_]*", Name.Attribute),
            (r"\.\.|==|!=|<=|>=|[<>&|=]", Operator),
            (r"[{}\[\]():,.?]", Punctuation),
            (r"\s+", Whitespace),
            (r"[\s\S]", Text),
        ],
        # A type, after the name of a property, the `=` of an alias, `with`, `for` or `|`. Its
        # names are types, whatever their case, until a default value, a refinement or the end
        # of the line.
        "type": [
            (r"[ \t]+", Whitespace),
            (r"\bwhere\b", Keyword, "#pop"),
            (r"=", Operator, "#pop"),
            # In `extension E with U for T`, the traits of `for` follow the traits of `with`.
            (r"\b(?:with|for)\b", Keyword),
            (rf"{_IDENT}(?=\.[A-Za-z_])", Name.Namespace),
            (_IDENT, Name.Class),
            (r"[|&]", Operator),
            (r"[\[\]:?.]", Punctuation),
            default("#pop"),
        ],
        "qualified-name": [
            (r"[ \t]+", Whitespace),
            (_IDENT, Name.Namespace),
            (r"\.", Punctuation),
            default("#pop"),
        ],
        # The rest of a line of a doc comment, after its `///`.
        "doc": [
            (r"\n", Whitespace, "#pop"),
            # An inline code span is opaque, and an escaped `[` or an image opens no reference.
            (r"`+[^`\n]*`+", String.Doc),
            (r"\\.", String.Doc),
            (r"!\[", String.Doc),
            (_TWO_PART_REF, _reference),
            (_SHORTCUT_REF, _reference),
            (r"[^\n`\\!\[]+", String.Doc),
            (r".", String.Doc),
        ],
        "doc-fence": [
            (r"[ \t]+", Whitespace),
            (r"///[ \t]*(?:```|~~~)[^\n]*\n?", String.Doc, "#pop"),
            (r"///[^\n]*\n?", String.Doc),
            default("#pop"),
        ],
    }


class XdlLexer(RegexLexer):
    """The XDL configuration language."""

    name = "XDL"
    aliases = ["xdl"]
    filenames = ["*.xdl"]

    tokens = {
        "root": [
            (r"///[^\n]*", String.Doc),
            (r"//[^\n]*", Comment.Single),
            *_LITERALS,
            (r"\b(?:true|false)\b", Keyword.Constant),
            (r"\b[A-Z][A-Za-z0-9_]*(?=\s*\{)", Name.Class),
            # The server colors the name of a block that is a value as a type, and the name of a
            # property as a property: in `test jupiterSuite { … }`, `jupiterSuite` names a block.
            (
                r"([a-z_][\w-]*)([ \t]+)([a-z_][\w-]*)(?=\s*\{)",
                bygroups(Name.Attribute, Whitespace, Name.Class),
            ),
            (r"[A-Za-z_][\w-]*(?=\s*:)", Name.Variable),
            (r"[a-z_][\w-]*", Name.Attribute),
            # An element of a list, or the value of an entry of a map, can be a block.
            (r"[\[,:]", Punctuation, "value"),
            (r"[{}\]().]", Punctuation),
            (r"[=&]", Operator),
            (r"\s+", Whitespace),
            (r"[\s\S]", Text),
        ],
        "value": [
            (r"\s+", Whitespace),
            (r"///[^\n]*", String.Doc),
            (r"//[^\n]*", Comment.Single),
            (r"[a-z_][\w-]*(?=\s*\{)", Name.Class, "#pop"),
            default("#pop"),
        ],
    }
