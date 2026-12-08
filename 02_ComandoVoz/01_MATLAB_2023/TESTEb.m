% Carregar o arquivo de referência
load('referencia_palavras.mat');

fs = 48000; % Taxa de amostragem
nBits = 16; % Número de bits por amostra
nChannels = 1; % Número de canais (1 para mono, 2 para estéreo)
recObj = audiorecorder(fs, nBits, nChannels);

disp('Iniciando a gravação...');
recordblocking(recObj, 3); % Grava por 3 segundos
disp('Gravação terminada.');

audiowrite('TestE.wav', getaudiodata(recObj, "int16"), fs);

% Suponha que você tenha uma nova gravação
[audio, fs] = audioread('TestE.wav');
[f, P1] = normalizar_sinal(audio, fs);

nova_features = extrair_caracteristicas(f, P1);

% Inicializar variáveis para guardar a melhor correspondência
melhor_palavra = '';
melhor_distancia = inf;
melhor_num = 0;

% Iterar sobre todas as palavras e suas versões
for i = 1:length(palavras)
    for j = 1:length(palavras(i).versoes)
        % Recuperar características da versão de referência
        ref_features = palavras(i).versoes(j).caracteristicas;
        
        % Calcular a distância euclidiana entre as características
        distancia_total = norm(nova_features - ref_features);
        
        % Atualizar a melhor correspondência se a distância atual for menor
        if distancia_total < melhor_distancia
            melhor_distancia = distancia_total;
            melhor_palavra = palavras(i).nome;
            melhor_num = palavras(i).num;
        end
    end
end

% Exibir a palavra correspondente
disp(['A palavra reconhecida é: ', melhor_palavra]);
command = melhor_num;


% Define the serial port and baud rate
serialPort = 'COM5';
baudRate = 115200;

% Check for existing connections and close them
if ~isempty(instrfind)
    fclose(instrfind);
    delete(instrfind);
end

% Create a serialport object
esp8266 = serialport(serialPort, baudRate);

% Send commands to turn on LEDs
write(esp8266, command, "char");