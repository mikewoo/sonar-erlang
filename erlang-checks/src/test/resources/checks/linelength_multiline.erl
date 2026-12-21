-module(linelength_multiline).

-moduledoc """
Only physical lines are measured. A triple-quoted string that spans several
lines is fine as long as each of its lines is short, even when the string
as a whole is much longer than one hundred characters.
""".

-doc """
Short first line.
This line inside the documentation string is longer than one hundred characters, so it is marked here.
Short last line.
""".
hello() ->
    S = "a regular string that starts on this line and goes on
in the next line, which together are longer than one hundred characters",
    T = "a regular string with a long line in the middle
this line belongs to a regular string and is longer than one hundred characters, so it is marked as well
and a short last line",
    {S, T}.