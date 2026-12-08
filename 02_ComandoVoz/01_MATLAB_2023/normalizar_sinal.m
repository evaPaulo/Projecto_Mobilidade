function [P1, f] = normalizar_sinal(audio, fs)
    
    audio = audio(:,1);
    audio = audio / max(abs(audio));
    N = length(audio);
    Y = fft(audio);
    P2 = abs(Y/N);
    P1 = P2(1:N/2+1);
    P1(2:end-1) = 2*P1(2:end-1);
    f = fs*(0:(N/2))/N;

end