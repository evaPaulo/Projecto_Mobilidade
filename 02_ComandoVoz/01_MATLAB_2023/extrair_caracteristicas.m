function features = extrair_caracteristicas(f, P1)
    % Calcular estatísticas das frequências
    mean_freq = mean(f);
    std_freq = std(f);
    median_freq = median(f);
    max_freq = max(f);
    min_freq = min(f);
    
    % Calcular estatísticas das amplitudes
    mean_amp = mean(P1);
    std_amp = std(P1);
    median_amp = median(P1);
    max_amp = max(P1);
    min_amp = min(P1);
    
    % Concatenar todas as características em um vetor
    features = [mean_freq, std_freq, median_freq, max_freq, min_freq];
    % , mean_amp, std_amp, median_amp, max_amp, min_amp];
end