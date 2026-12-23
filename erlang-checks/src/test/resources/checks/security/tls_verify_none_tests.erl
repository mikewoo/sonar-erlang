-module(tls_verify_none_tests).
-export([f/2]).

f(H, Opts) ->
    ssl:connect(H, 443, [{verify, verify_none}]),
    fast_tls:tcp_to_tls(H, [verify_none | Opts]),
    #{verify => verify_none}.
